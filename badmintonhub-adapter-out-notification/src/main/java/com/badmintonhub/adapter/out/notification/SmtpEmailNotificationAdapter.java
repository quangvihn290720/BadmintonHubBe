package com.badmintonhub.adapter.out.notification;

import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

public class SmtpEmailNotificationAdapter {

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public SmtpEmailNotificationAdapter(final JavaMailSender mailSender, @Value("${NOTIFICATION_EMAIL_FROM:}") final String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void send(final NotificationCommand command) {
        if (command.channel() != NotificationChannel.EMAIL) {
            return;
        }
        final SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(fromAddress);
        message.setSubject(command.subject());
        message.setText(command.message());
        mailSender.send(message);
    }

    public boolean supports(final NotificationCommand command) {
        return command.channel() == NotificationChannel.EMAIL;
    }
}
