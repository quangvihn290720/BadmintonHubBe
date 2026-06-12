package com.badmintonhub.adapter.out.notification;

import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.Map;

public class TelegramNotificationAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramNotificationAdapter.class);

    private final RestClient restClient;
    private final String botToken;
    private final String chatId;

    public TelegramNotificationAdapter(final String botToken, final String chatId) {
        this.botToken = botToken;
        this.chatId = chatId;
        this.restClient = RestClient.create();
    }

    public void send(final NotificationCommand command) {
        if (!supports(command)) {
            return;
        }
        if (!StringUtils.hasText(botToken) || !StringUtils.hasText(chatId)) {
            LOGGER.warn("Telegram skipped — set TELEGRAM_BOT_TOKEN and TELEGRAM_CHAT_ID");
            return;
        }

        final String text = command.message();
        try {
            restClient.post()
                    .uri("https://api.telegram.org/bot{token}/sendMessage", botToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", text))
                    .retrieve()
                    .toBodilessEntity();
            LOGGER.info("Telegram sent: {}", command.subject());
        } catch (RuntimeException exception) {
            LOGGER.error("Telegram failed for '{}': {}", command.subject(), exception.getMessage());
            throw exception;
        }
    }

    public boolean supports(final NotificationCommand command) {
        return command.channel() == NotificationChannel.TELEGRAM;
    }
}
