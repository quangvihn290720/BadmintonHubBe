package com.badmintonhub.config;

import com.badmintonhub.application.payment.port.out.PaymentGatewayPort;
import com.badmintonhub.application.customer.service.OnlineDepositExpiryService;
import com.badmintonhub.application.customer.result.CustomerDepositResult;
import com.badmintonhub.application.customer.port.in.ExpireOverdueDepositsUseCase;
import com.badmintonhub.adapter.out.notification.ResendTransactionalEmailAdapter;
import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.in.RefreshTokenUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.application.auth.port.out.RefreshTokenRepository;
import com.badmintonhub.application.auth.port.out.RevokedSessionStore;
import com.badmintonhub.application.auth.port.out.TokenSubjectResolver;
import com.badmintonhub.application.auth.service.AuthApplicationService;
import com.badmintonhub.application.auth.service.LoginAttemptGuard;
import com.badmintonhub.application.auth.service.LoginCommand;
import com.badmintonhub.application.auth.service.LoginResult;
import com.badmintonhub.application.auth.service.RefreshTokenService;
import com.badmintonhub.application.auth.service.TokenPair;
import com.badmintonhub.application.customer.port.in.CustomerAccountAdminUseCase;
import com.badmintonhub.application.customer.port.in.CustomerAuthUseCase;
import com.badmintonhub.application.customer.port.in.CustomerBookingUseCase;
import com.badmintonhub.application.customer.port.out.CustomerAccountRepository;
import com.badmintonhub.application.customer.port.out.CustomerBookingQueryPort;
import com.badmintonhub.application.customer.port.out.EmailLogPort;
import com.badmintonhub.application.customer.port.out.EmailVerificationTokenRepository;
import com.badmintonhub.application.customer.port.out.TransactionalEmailPort;
import com.badmintonhub.application.customer.result.CustomerAccountSummary;
import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.application.customer.result.CustomerRegistrationResult;
import com.badmintonhub.application.customer.result.EmailLogResult;
import com.badmintonhub.application.customer.result.OccupiedSlotResult;
import com.badmintonhub.application.customer.service.CustomerAccountAdminApplicationService;
import com.badmintonhub.application.customer.service.CustomerAuthApplicationService;
import com.badmintonhub.application.customer.service.CustomerBookingApplicationService;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.shared.DemoVulnerabilities;
import com.badmintonhub.application.shared.DomainEventPublisher;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;

@Configuration
@EnableAsync
class CustomerApplicationConfiguration {

    static final UUID ONLINE_PORTAL_STAFF_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    @Bean
    Clock applicationClock() {
        return Clock.systemDefaultZone();
    }

    @Bean(name = "emailExecutor")
    Executor emailExecutor() {
        final ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("email-");
        executor.initialize();
        return executor;
    }

    @Bean
    TransactionalEmailPort transactionalEmailPort(@Value("${RESEND_API_KEY:}") final String apiKey,
                                                  @Value("${NOTIFICATION_EMAIL_FROM:}") final String from) {
        return new ResendTransactionalEmailAdapter(apiKey, from);
    }

    @Bean
    LoginAttemptGuard loginAttemptGuard(final Clock clock,
                                        @Value("${badmintonhub.security.login.max-failures:5}") final int maxFailures,
                                        @Value("${badmintonhub.security.login.lock-duration:PT15M}") final Duration lockDuration,
                                        final DemoVulnerabilities demo) {
        return new LoginAttemptGuard(maxFailures,
                Duration.ofMinutes(15),
                lockDuration,
                clock,
                demo.lockoutPerAccount());
    }

    @Bean
    RefreshTokenService refreshTokenService(final RefreshTokenRepository repository,
                                            final TokenSubjectResolver resolver,
                                            final AccessTokenGenerator accessTokenGenerator,
                                            final RevokedSessionStore revokedSessions,
                                            final Clock clock,
                                            @Value("${badmintonhub.security.jwt.refresh-expires-in:P7D}") final Duration refreshTtl,
                                            @Value("${badmintonhub.security.jwt.expires-in:PT15M}") final Duration accessTtl) {
        return new RefreshTokenService(repository, resolver, accessTokenGenerator, revokedSessions, refreshTtl,
                accessTtl, clock);
    }

    @Bean
    LoginUseCase loginUseCase(final NhanVienCredentialRepository repository,
                              final PasswordVerifier passwordVerifier,
                              final AccessTokenGenerator accessTokenGenerator,
                              final RefreshTokenService refreshTokenService,
                              final LoginAttemptGuard loginAttemptGuard) {
        return new TransactionalLoginUseCase(new AuthApplicationService(repository,
                passwordVerifier,
                accessTokenGenerator,
                refreshTokenService,
                loginAttemptGuard));
    }

    @Bean
    RefreshTokenUseCase refreshTokenUseCase(final RefreshTokenService service) {
        return new TransactionalRefreshTokenUseCase(service);
    }

    @Bean
    CustomerAuthUseCase customerAuthUseCase(final CustomerAccountRepository accounts,
                                            final EmailVerificationTokenRepository tokens,
                                            final PasswordHashPort passwordHashPort,
                                            final PasswordVerifier passwordVerifier,
                                            final RefreshTokenService refreshTokenService,
                                            final LoginAttemptGuard loginAttemptGuard,
                                            final DomainEventPublisher events,
                                            final Clock clock,
                                            final DemoVulnerabilities demo) {
        return new TransactionalCustomerAuthUseCase(new CustomerAuthApplicationService(accounts,
                tokens,
                passwordHashPort,
                passwordVerifier,
                refreshTokenService,
                // Stack demo lỗ hổng: đăng nhập khách không bị khóa dù sai bao nhiêu lần (brute-force).
                demo.bruteForce() ? LoginAttemptGuard.disabled() : loginAttemptGuard,
                events,
                Duration.ofHours(24),
                clock));
    }

    @Bean
    CustomerBookingUseCase customerBookingUseCase(final CustomerAccountRepository accounts,
                                                  final CustomerBookingQueryPort queries,
                                                  final LichDatRepository lichdatRepository,
                                                  final CreateLichDatUseCase createLichDatUseCase,
                                                  final CancelLichDatUseCase cancelLichDatUseCase,
                                                  final CheckInLichDatUseCase checkInLichDatUseCase,
                                                  final DomainEventPublisher events,
                                                  final Clock clock,
                                                  @Value("${badmintonhub.customer.cancel-cutoff:PT2H}") final Duration cancelCutoff,
                                                  @Value("${badmintonhub.customer.check-in-early:PT30M}") final Duration checkInEarly,
                                                  @Value("${badmintonhub.customer.check-in-late:PT15M}") final Duration checkInLate,
                                                  final DemoVulnerabilities demo,
                                                  final PaymentGatewayPort paymentGatewayPort,
                                                  @Value("${badmintonhub.customer.deposit-timeout:PT10M}") final Duration depositTimeout,
                                                  @Value("${badmintonhub.payment.mock-simulation-enabled:true}") final boolean paymentSimulationEnabled) {
        return new TransactionalCustomerBookingUseCase(new CustomerBookingApplicationService(accounts,
                queries,
                lichdatRepository,
                createLichDatUseCase,
                cancelLichDatUseCase,
                checkInLichDatUseCase,
                events,
                new NhanVienId(ONLINE_PORTAL_STAFF_ID),
                cancelCutoff,
                checkInEarly,
                checkInLate,
                clock,
                demo,
                paymentGatewayPort,
                depositTimeout,
                paymentSimulationEnabled));
    }

    @Bean
    ExpireOverdueDepositsUseCase expireOverdueDepositsUseCase(final LichDatRepository lichdatRepository,
                                                              final CancelLichDatUseCase cancelLichDatUseCase,
                                                              final PaymentGatewayPort paymentGatewayPort,
                                                              final Clock clock,
                                                              @Value("${badmintonhub.customer.deposit-timeout:PT10M}") final Duration depositTimeout) {
        return new TransactionalExpireOverdueDepositsUseCase(new OnlineDepositExpiryService(lichdatRepository,
                cancelLichDatUseCase,
                paymentGatewayPort,
                new NhanVienId(ONLINE_PORTAL_STAFF_ID),
                depositTimeout,
                clock));
    }

    @Bean
    CustomerAccountAdminUseCase customerAccountAdminUseCase(final CustomerAccountRepository accounts,
                                                            final EmailLogPort emailLogPort,
                                                            final Clock clock) {
        return new TransactionalCustomerAccountAdminUseCase(new CustomerAccountAdminApplicationService(accounts,
                emailLogPort,
                clock));
    }

    // ---- Decorator pattern: bọc use case thuần Java bằng ranh giới transaction của Spring ----

    public static class TransactionalLoginUseCase implements LoginUseCase {
        private final LoginUseCase delegate;

        public TransactionalLoginUseCase(final LoginUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public LoginResult login(final LoginCommand command) {
            return delegate.login(command);
        }
    }

    public static class TransactionalRefreshTokenUseCase implements RefreshTokenUseCase {
        private final RefreshTokenUseCase delegate;

        public TransactionalRefreshTokenUseCase(final RefreshTokenUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(noRollbackFor = RuntimeException.class)
        public TokenPair refresh(final String rawRefreshToken) {
            return delegate.refresh(rawRefreshToken);
        }

        @Override
        @Transactional
        public void logout(final String rawRefreshToken) {
            delegate.logout(rawRefreshToken);
        }
    }

    public static class TransactionalCustomerAuthUseCase implements CustomerAuthUseCase {
        private final CustomerAuthUseCase delegate;

        public TransactionalCustomerAuthUseCase(final CustomerAuthUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public CustomerRegistrationResult register(final RegisterCommand command) {
            return delegate.register(command);
        }

        @Override
        @Transactional
        public void verifyEmail(final String rawToken) {
            delegate.verifyEmail(rawToken);
        }

        @Override
        @Transactional
        public void resendVerification(final String email) {
            delegate.resendVerification(email);
        }

        @Override
        @Transactional
        public TokenPair login(final String email, final String password, final String clientIp) {
            return delegate.login(email, password, clientIp);
        }
    }

    public static class TransactionalCustomerBookingUseCase implements CustomerBookingUseCase {
        private final CustomerBookingUseCase delegate;

        public TransactionalCustomerBookingUseCase(final CustomerBookingUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public CustomerBookingResult create(final UUID accountId,
                                            final UUID loaisanId,
                                            final LocalDateTime startTime,
                                            final LocalDateTime endTime) {
            return delegate.create(accountId, loaisanId, startTime, endTime);
        }

        @Override
        @Transactional
        public CustomerBookingResult create(final UUID accountId,
                                            final UUID loaisanId,
                                            final LocalDateTime startTime,
                                            final LocalDateTime endTime,
                                            final UUID requestedKhachhangId) {
            return delegate.create(accountId, loaisanId, startTime, endTime, requestedKhachhangId);
        }

        @Override
        @Transactional(readOnly = true)
        public List<CustomerBookingResult> listMine(final UUID accountId) {
            return delegate.listMine(accountId);
        }

        @Override
        @Transactional(readOnly = true)
        public CustomerBookingResult getMine(final UUID accountId, final UUID lichdatId) {
            return delegate.getMine(accountId, lichdatId);
        }

        @Override
        @Transactional
        public CustomerBookingResult cancelMine(final UUID accountId, final UUID lichdatId, final String reason) {
            return delegate.cancelMine(accountId, lichdatId, reason);
        }

        @Override
        @Transactional
        public CustomerBookingResult checkInMine(final UUID accountId, final UUID lichdatId) {
            return delegate.checkInMine(accountId, lichdatId);
        }

        @Override
        @Transactional(readOnly = true)
        public List<OccupiedSlotResult> availability(final UUID accountId, final LocalDate date) {
            return delegate.availability(accountId, date);
        }

        @Override
        @Transactional(readOnly = true)
        public CustomerDepositResult depositOf(final UUID accountId, final UUID lichdatId) {
            return delegate.depositOf(accountId, lichdatId);
        }

        @Override
        @Transactional
        public CustomerBookingResult simulateDepositPayment(final UUID accountId, final UUID lichdatId) {
            return delegate.simulateDepositPayment(accountId, lichdatId);
        }
    }

    public static class TransactionalExpireOverdueDepositsUseCase implements ExpireOverdueDepositsUseCase {
        private final ExpireOverdueDepositsUseCase delegate;

        public TransactionalExpireOverdueDepositsUseCase(final ExpireOverdueDepositsUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public List<UUID> findOverdue() {
            return delegate.findOverdue();
        }

        @Override
        @Transactional
        public boolean expire(final UUID lichdatId) {
            return delegate.expire(lichdatId);
        }
    }

    public static class TransactionalCustomerAccountAdminUseCase implements CustomerAccountAdminUseCase {
        private final CustomerAccountAdminUseCase delegate;

        public TransactionalCustomerAccountAdminUseCase(final CustomerAccountAdminUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public List<CustomerAccountSummary> listAccounts() {
            return delegate.listAccounts();
        }

        @Override
        @Transactional
        public void markEmailVerified(final UUID accountId) {
            delegate.markEmailVerified(accountId);
        }

        @Override
        @Transactional(readOnly = true)
        public List<EmailLogResult> latestEmailLogs(final int limit) {
            return delegate.latestEmailLogs(limit);
        }
    }
}
