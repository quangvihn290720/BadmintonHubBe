package com.badmintonhub.adapter.events;

import com.badmintonhub.application.customer.event.CustomerBookingNotification;
import com.badmintonhub.application.customer.event.VerificationEmailRequested;
import com.badmintonhub.application.customer.port.out.EmailLogPort;
import com.badmintonhub.application.customer.port.out.TransactionalEmailPort;
import com.badmintonhub.application.shared.SecureTokens;
import com.badmintonhub.domain.taikhoan.EmailAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

/**
 * Observer: lắng nghe sự kiện nghiệp vụ SAU KHI transaction commit rồi gửi email qua Resend (bất đồng bộ), sau đó ghi
 * nhật ký vào email_notification_logs. Dữ liệu người dùng được escape HTML (chống XSS trong email).
 */
@Component
class CustomerEmailNotificationListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomerEmailNotificationListener.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final TransactionalEmailPort emailPort;
    private final EmailLogPort emailLogPort;
    private final String publicApiUrl;
    private final String publicFrontendUrl;

    CustomerEmailNotificationListener(final TransactionalEmailPort emailPort, final EmailLogPort emailLogPort,
                                      @Value("${badmintonhub.public-api-url:http://localhost:8080}") final String publicApiUrl,
                                      @Value("${badmintonhub.public-frontend-url:}") final String publicFrontendUrl) {
        this.emailPort = emailPort;
        this.emailLogPort = emailLogPort;
        this.publicApiUrl = publicApiUrl.replaceAll("/+$", "");
        this.publicFrontendUrl = publicFrontendUrl.replaceAll("/+$", "");
    }

    @Async("emailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onVerificationRequested(final VerificationEmailRequested event) {
        // Ưu tiên trang xác thực trên frontend; nếu chưa cấu hình thì dùng endpoint API.
        final String base = publicFrontendUrl.isBlank()
                ? publicApiUrl + "/api/v1/customer/auth/verify-email"
                : publicFrontendUrl + "/khach/xac-thuc";
        final String link = base + "?token=" + URLEncoder.encode(event.rawToken(), StandardCharsets.UTF_8);
        final String html = """
                <div style="font-family:Arial,sans-serif">
                  <h2>BadmintonHub - Xác thực email</h2>
                  <p>Xin chào %s,</p>
                  <p>Vui lòng bấm vào liên kết dưới đây để kích hoạt tài khoản (hết hạn sau 24 giờ):</p>
                  <p><a href="%s">Xác thực tài khoản</a></p>
                  <p>Nếu bạn không đăng ký, hãy bỏ qua email này.</p>
                </div>
                """.formatted(HtmlUtils.htmlEscape(event.fullName()), HtmlUtils.htmlEscape(link));
        deliver("VERIFY_EMAIL", event.email(), "[BadmintonHub] Xác thực tài khoản", html);
    }

    @Async("emailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onBookingChanged(final CustomerBookingNotification event) {
        final String action = switch (event.type()) {
            case CREATED -> "đã được tạo";
            case CANCELLED -> "đã được hủy";
            case CHECKED_IN -> "đã check-in thành công";
        };
        final String html = """
                <div style="font-family:Arial,sans-serif">
                  <h2>BadmintonHub - Lịch đặt sân</h2>
                  <p>Xin chào %s,</p>
                  <p>Lịch đặt sân <b>%s</b> %s.</p>
                  <p>Thời gian: %s - %s</p>
                </div>
                """.formatted(HtmlUtils.htmlEscape(event.fullName()), HtmlUtils.htmlEscape(event.lichdatCode()), action,
                event.startTime().format(TIME), event.endTime().format(TIME));
        deliver("BOOKING_" + event.type().name(),
                event.email(),
                "[BadmintonHub] Lịch " + event.lichdatCode() + " " + action,
                html);
    }

    private void deliver(final String eventType, final String recipient, final String subject, final String html) {
        TransactionalEmailPort.SendResult result;
        try {
            result = emailPort.send(recipient, subject, html);
        } catch (RuntimeException exception) {
            result = TransactionalEmailPort.SendResult.failed("UNKNOWN", exception.getMessage());
        }
        try {
            emailLogPort.record(eventType,
                    new EmailAddress(recipient).masked(),
                    SecureTokens.sha256(recipient),
                    subject,
                    result.status(),
                    result.provider(),
                    result.messageId(),
                    result.error());
        } catch (RuntimeException exception) {
            LOGGER.error("Failed to record email log for {}: {}", eventType, exception.getMessage());
        }
    }
}
