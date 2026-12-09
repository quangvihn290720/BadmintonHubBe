package com.badmintonhub.adapter.out.notification;

import com.badmintonhub.application.notification.NotificationChannel;
import com.badmintonhub.application.notification.NotificationCommand;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

public class ResendEmailNotificationAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(ResendEmailNotificationAdapter.class);

    private final Resend resend;
    private final String fromAddress;
    private final String toAddress;

    public ResendEmailNotificationAdapter(final String apiKey, final String fromAddress, final String toAddress) {
        this.resend = new Resend(apiKey);
        this.fromAddress = fromAddress;
        this.toAddress = StringUtils.hasText(toAddress) ? toAddress : fromAddress;
    }

    public void send(final NotificationCommand command) {
        if (!supports(command)) {
            return;
        }
        if (!StringUtils.hasText(fromAddress) || !StringUtils.hasText(toAddress)) {
            LOGGER.warn("Resend email skipped — set NOTIFICATION_EMAIL_FROM and NOTIFICATION_EMAIL_TO");
            return;
        }

        final String html = StringUtils.hasText(command.htmlMessage())
                ? command.htmlMessage()
                : "<pre>" + escapeHtml(command.message()) + "</pre>";

        final CreateEmailOptions options = CreateEmailOptions.builder()
                .from(fromAddress)
                .to(toAddress)
                .subject(command.subject())
                .html(html)
                .build();

        try {
            final CreateEmailResponse response = resend.emails().send(options);
            LOGGER.info("Resend email sent to {}: {} (id={})", toAddress, command.subject(), response.getId());
        } catch (ResendException exception) {
            LOGGER.error("Resend email failed for '{}': {}", command.subject(), exception.getMessage());
            throw new IllegalStateException("Failed to send email via Resend API", exception);
        }
    }

    public boolean supports(final NotificationCommand command) {
        return command.channel() == NotificationChannel.EMAIL;
    }

    private static String escapeHtml(final String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
