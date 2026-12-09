package com.badmintonhub.adapter.out.notification;

import com.badmintonhub.application.customer.port.out.TransactionalEmailPort;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

/**
 * Gửi email giao dịch qua Resend HTTP API. Không có API key -> SKIPPED (không ném lỗi).
 */
public class ResendTransactionalEmailAdapter implements TransactionalEmailPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(ResendTransactionalEmailAdapter.class);
    private static final String PROVIDER = "RESEND";

    private final Resend resend;
    private final String fromAddress;

    public ResendTransactionalEmailAdapter(final String apiKey, final String fromAddress) {
        this.resend = StringUtils.hasText(apiKey) ? new Resend(apiKey) : null;
        this.fromAddress = fromAddress;
    }

    @Override
    public SendResult send(final String to, final String subject, final String html) {
        if (resend == null || !StringUtils.hasText(fromAddress)) {
            LOGGER.warn("Transactional email skipped: RESEND_API_KEY / NOTIFICATION_EMAIL_FROM not configured");
            return SendResult.skipped(PROVIDER, "Resend is not configured");
        }
        try {
            final CreateEmailResponse response = resend.emails().send(CreateEmailOptions.builder()
                    .from(fromAddress).to(to).subject(subject).html(html).build());
            LOGGER.info("Transactional email sent via Resend: subject='{}' id={}", subject, response.getId());
            return SendResult.sent(PROVIDER, response.getId());
        } catch (ResendException | RuntimeException exception) {
            LOGGER.error("Transactional email via Resend failed: {}", exception.getMessage());
            return SendResult.failed(PROVIDER, exception.getMessage());
        }
    }
}
