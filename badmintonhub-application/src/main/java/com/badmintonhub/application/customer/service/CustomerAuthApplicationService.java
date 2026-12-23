package com.badmintonhub.application.customer.service;

import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.application.auth.service.LoginAttemptGuard;
import com.badmintonhub.application.auth.service.RefreshTokenService;
import com.badmintonhub.application.auth.service.TokenPair;
import com.badmintonhub.application.customer.event.VerificationEmailRequested;
import com.badmintonhub.application.customer.port.in.CustomerAuthUseCase;
import com.badmintonhub.application.customer.port.out.CustomerAccountRepository;
import com.badmintonhub.application.customer.port.out.EmailVerificationTokenRepository;
import com.badmintonhub.application.customer.result.CustomerRegistrationResult;
import com.badmintonhub.application.shared.DomainEventPublisher;
import com.badmintonhub.application.shared.SecureTokens;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.taikhoan.CustomerAccount;
import com.badmintonhub.domain.taikhoan.EmailAddress;
import com.badmintonhub.domain.taikhoan.PasswordPolicy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public class CustomerAuthApplicationService implements CustomerAuthUseCase {

    private static final Pattern PHONE = Pattern.compile("^(\\+84|0)[0-9]{9,10}$");
    private static final Pattern NAME = Pattern.compile("^[\\p{L}\\p{M} .'-]{2,100}$");

    private final CustomerAccountRepository accounts;
    private final EmailVerificationTokenRepository verificationTokens;
    private final PasswordHashPort passwordHasher;
    private final PasswordVerifier passwordVerifier;
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptGuard loginAttemptGuard;
    private final DomainEventPublisher events;
    private final Duration verificationTtl;
    private final Clock clock;
    /**
     * Hash giả để so sánh khi email không tồn tại. Tạo bằng chính bộ băm của mật khẩu thật nên cùng chi phí,
     * thời gian phản hồi không lộ email nào có tài khoản.
     */
    private final String dummyPasswordHash;

    public CustomerAuthApplicationService(final CustomerAccountRepository accounts,
                                          final EmailVerificationTokenRepository verificationTokens,
                                          final PasswordHashPort passwordHasher,
                                          final PasswordVerifier passwordVerifier,
                                          final RefreshTokenService refreshTokenService,
                                          final LoginAttemptGuard loginAttemptGuard,
                                          final DomainEventPublisher events,
                                          final Duration verificationTtl,
                                          final Clock clock) {
        this.accounts = Objects.requireNonNull(accounts);
        this.verificationTokens = Objects.requireNonNull(verificationTokens);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.passwordVerifier = Objects.requireNonNull(passwordVerifier);
        this.refreshTokenService = Objects.requireNonNull(refreshTokenService);
        this.loginAttemptGuard = Objects.requireNonNull(loginAttemptGuard);
        this.events = Objects.requireNonNull(events);
        this.verificationTtl = Objects.requireNonNull(verificationTtl);
        this.clock = Objects.requireNonNull(clock);
        this.dummyPasswordHash = passwordHasher.hash(SecureTokens.newToken());
    }

    @Override
    public CustomerRegistrationResult register(final RegisterCommand command) {
        final EmailAddress email = new EmailAddress(command.email());
        final String fullName = command.fullName() == null ? "" : command.fullName().trim();
        final String phone = command.phoneNumber() == null ? "" : command.phoneNumber().trim();
        if (!NAME.matcher(fullName).matches()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Full name is invalid");
        }
        if (!PHONE.matcher(phone).matches()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Phone number is invalid");
        }
        PasswordPolicy.validate(command.password());

        if (accounts.emailOrPhoneTaken(email, phone)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Email or phone number is already registered");
        }

        final KhachHangId khachhangId = accounts.createKhachHang(fullName, phone, email);
        final CustomerAccount account =
                CustomerAccount.register(khachhangId, email, fullName, passwordHasher.hash(command.password()));
        accounts.insert(account);
        issueVerification(account);
        return new CustomerRegistrationResult(account.getId(), email.value(), account.isEmailVerified());
    }

    @Override
    public void verifyEmail(final String rawToken) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > 200) {
            throw invalidToken();
        }
        final Instant now = clock.instant();
        final CustomerAccount account = verificationTokens.consume(SecureTokens.sha256(rawToken), now)
                .flatMap(accounts::findById)
                .orElseThrow(this::invalidToken);
        account.verifyEmail(now);
        accounts.markEmailVerified(account);
    }

    @Override
    public void resendVerification(final String rawEmail) {
        // Luôn trả về thành công để không lộ email nào đã đăng ký (chống user enumeration).
        parseEmail(rawEmail).flatMap(accounts::findByEmail)
                .filter(account -> !account.isEmailVerified())
                .ifPresent(account -> {
                    verificationTokens.invalidateAll(account.getId(), clock.instant());
                    issueVerification(account);
                });
    }

    @Override
    public TokenPair login(final String rawEmail, final String password, final String clientIp) {
        final String guardKey = "customer:" + (rawEmail == null ? "" : rawEmail);
        loginAttemptGuard.ensureNotLocked(guardKey, clientIp);

        final Optional<CustomerAccount> account = parseEmail(rawEmail).flatMap(accounts::findByEmail);
        final String hash = account.map(CustomerAccount::getPasswordHash).orElse(dummyPasswordHash);
        final boolean passwordOk = password != null && passwordVerifier.matches(password, hash);

        if (account.isEmpty() || !passwordOk) {
            loginAttemptGuard.recordFailure(guardKey, clientIp);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials");
        }
        account.get().ensureCanLogin();
        loginAttemptGuard.recordSuccess(guardKey, clientIp);
        return refreshTokenService.issue(TokenSubject.customer(account.get().getId(),
                account.get().getEmail().value()));
    }

    private void issueVerification(final CustomerAccount account) {
        final String raw = SecureTokens.newToken();
        final Instant expiresAt = clock.instant().plus(verificationTtl);
        verificationTokens.save(account.getId(), SecureTokens.sha256(raw), expiresAt);
        events.publish(new VerificationEmailRequested(account.getId(),
                account.getEmail().value(),
                account.getFullName(),
                raw,
                expiresAt));
    }

    private Optional<EmailAddress> parseEmail(final String raw) {
        try {
            return Optional.of(new EmailAddress(raw));
        } catch (BusinessException exception) {
            return Optional.empty();
        }
    }

    private BusinessException invalidToken() {
        return new BusinessException(ErrorCode.VALIDATION_ERROR, "Invalid or expired verification token");
    }
}
