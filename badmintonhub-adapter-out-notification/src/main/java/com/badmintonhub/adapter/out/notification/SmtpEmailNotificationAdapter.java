package com.badmintonhub.adapter.out.notification;

import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.NotificationChannel;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.util.StringUtils;

public class SmtpEmailNotificationAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(SmtpEmailNotificationAdapter.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String toAddress;

    public SmtpEmailNotificationAdapter(
            final JavaMailSender mailSender,
            final String fromAddress,
            final String toAddress
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.toAddress = StringUtils.hasText(toAddress) ? toAddress : fromAddress;
    }

    public void send(final NotificationCommand command) {
        if (!supports(command)) {
            return;
        }
        if (!StringUtils.hasText(fromAddress) || !StringUtils.hasText(toAddress)) {
            LOGGER.warn("Email skipped — set NOTIFICATION_EMAIL_FROM and NOTIFICATION_EMAIL_TO");
            return;
        }

        try {
            if (StringUtils.hasText(command.htmlMessage())) {
                sendHtml(command);
            } else {
                sendPlain(command);
            }
            LOGGER.info("Email sent to {}: {}", toAddress, command.subject());
        } catch (MessagingException exception) {
            LOGGER.error("Email failed for '{}': {}", command.subject(), exception.getMessage());
            throw new IllegalStateException("Failed to send email notification", exception);
        }
    }

    private void sendHtml(final NotificationCommand command) throws MessagingException {
        final MimeMessage mimeMessage = mailSender.createMimeMessage();
        final MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
        helper.setFrom(fromAddress);
        helper.setTo(toAddress);
        helper.setSubject(command.subject());
        helper.setText(command.message(), command.htmlMessage());
        mailSender.send(mimeMessage);
    }

    private void sendPlain(final NotificationCommand command) {
        final var message = new org.springframework.mail.SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toAddress);
        message.setSubject(command.subject());
        message.setText(command.message());
        mailSender.send(message);
    }

    public boolean supports(final NotificationCommand command) {
        return command.channel() == NotificationChannel.EMAIL;
    }
}
