package com.badmintonhub.adapter.out.notification;

import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;

public class TelegramNotificationAdapter {

    private final RestClient restClient;
    private final String botToken;
    private final String chatId;

    public TelegramNotificationAdapter(@Value("${TELEGRAM_BOT_TOKEN:}") final String botToken, @Value("${TELEGRAM_CHAT_ID:}") final String chatId) {
        this.botToken = botToken;
        this.chatId = chatId;
        this.restClient = RestClient.create();
    }

    public void send(final NotificationCommand command) {
        if (command.channel() != NotificationChannel.TELEGRAM) {
            return;
        }
        final String text = "%s%n%n%s".formatted(command.subject(), command.message());
        restClient.post().uri("https://api.telegram.org/bot%s/sendMessage", botToken).body("""
                {"chat_id":"%s","text":"%s"}
                """.formatted(chatId, escapeJson(text)).trim()).header("Content-Type", "application/json").retrieve().toBodilessEntity();
    }

    public boolean supports(final NotificationCommand command) {
        return command.channel() == NotificationChannel.TELEGRAM;
    }

    private String escapeJson(final String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
