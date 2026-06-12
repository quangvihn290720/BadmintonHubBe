package com.badmintonhub.config;

import com.badmintonhub.adapter.out.notification.LoggingNotificationAdapter;
import com.badmintonhub.adapter.out.notification.ResendEmailNotificationAdapter;
import com.badmintonhub.adapter.out.notification.SmtpEmailNotificationAdapter;
import com.badmintonhub.adapter.out.notification.TelegramNotificationAdapter;
import com.badmintonhub.application.notification.port.out.NotificationPort;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
class NotificationConfiguration {

    @Bean
    LoggingNotificationAdapter loggingNotificationAdapter() {
        return new LoggingNotificationAdapter();
    }

    @Bean
    @ConditionalOnProperty(prefix = "badmintonhub.notification.email", name = "enabled", havingValue = "true")
    @ConditionalOnProperty(prefix = "badmintonhub.notification.email", name = "provider", havingValue = "resend", matchIfMissing = true)
    ResendEmailNotificationAdapter resendEmailNotificationAdapter(
            @Value("${RESEND_API_KEY:}") final String apiKey,
            @Value("${NOTIFICATION_EMAIL_FROM:}") final String fromAddress,
            @Value("${NOTIFICATION_EMAIL_TO:}") final String toAddress
    ) {
        return new ResendEmailNotificationAdapter(apiKey, fromAddress, toAddress);
    }

    @Bean
    @ConditionalOnProperty(prefix = "badmintonhub.notification.email", name = "enabled", havingValue = "true")
    @ConditionalOnProperty(prefix = "badmintonhub.notification.email", name = "provider", havingValue = "smtp")
    JavaMailSender javaMailSender(
            @Value("${SMTP_HOST:localhost}") final String host,
            @Value("${SMTP_PORT:587}") final int port,
            @Value("${SMTP_USERNAME:}") final String username,
            @Value("${SMTP_PASSWORD:}") final String password
    ) {
        final JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);
        final Properties properties = mailSender.getJavaMailProperties();
        properties.put("mail.smtp.auth", !username.isBlank());
        properties.put("mail.smtp.starttls.enable", "true");
        return mailSender;
    }

    @Bean
    @ConditionalOnProperty(prefix = "badmintonhub.notification.email", name = "enabled", havingValue = "true")
    @ConditionalOnProperty(prefix = "badmintonhub.notification.email", name = "provider", havingValue = "smtp")
    SmtpEmailNotificationAdapter smtpEmailNotificationAdapter(
            final JavaMailSender javaMailSender,
            @Value("${NOTIFICATION_EMAIL_FROM:}") final String fromAddress,
            @Value("${NOTIFICATION_EMAIL_TO:}") final String toAddress
    ) {
        return new SmtpEmailNotificationAdapter(javaMailSender, fromAddress, toAddress);
    }

    @Bean
    @ConditionalOnProperty(prefix = "badmintonhub.notification.telegram", name = "enabled", havingValue = "true")
    TelegramNotificationAdapter telegramNotificationAdapter(
            @Value("${TELEGRAM_BOT_TOKEN:}") final String botToken,
            @Value("${TELEGRAM_CHAT_ID:}") final String chatId
    ) {
        return new TelegramNotificationAdapter(botToken, chatId);
    }

    @Bean
    NotificationPort notificationPort(
            final LoggingNotificationAdapter loggingAdapter,
            final ObjectProvider<ResendEmailNotificationAdapter> resendEmailAdapterProvider,
            final ObjectProvider<SmtpEmailNotificationAdapter> smtpEmailAdapterProvider,
            final ObjectProvider<TelegramNotificationAdapter> telegramAdapterProvider,
            @Value("${NOTIFICATION_ENABLED:true}") final boolean enabled
    ) {
        return command -> {
            if (!enabled) {
                return;
            }
            loggingAdapter.send(command);
            resendEmailAdapterProvider.ifAvailable(adapter -> {
                if (adapter.supports(command)) {
                    adapter.send(command);
                }
            });
            smtpEmailAdapterProvider.ifAvailable(adapter -> {
                if (adapter.supports(command)) {
                    adapter.send(command);
                }
            });
            telegramAdapterProvider.ifAvailable(adapter -> {
                if (adapter.supports(command)) {
                    adapter.send(command);
                }
            });
        };
    }
}
