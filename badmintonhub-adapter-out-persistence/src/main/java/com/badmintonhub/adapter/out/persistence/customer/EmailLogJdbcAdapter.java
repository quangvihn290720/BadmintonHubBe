package com.badmintonhub.adapter.out.persistence.customer;

import com.badmintonhub.application.customer.port.out.EmailLogPort;
import com.badmintonhub.application.customer.result.EmailLogResult;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
class EmailLogJdbcAdapter implements EmailLogPort {

    private final NamedParameterJdbcTemplate jdbc;

    EmailLogJdbcAdapter(final NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void record(final String eventType,
                       final String recipientMasked,
                       final String recipientHash,
                       final String subject,
                       final String status,
                       final String provider,
                       final String providerMessageId,
                       final String errorMessage) {
        jdbc.update("""
                insert into email_notification_logs (id, event_type, recipient_masked, recipient_hash, subject, status, provider,
                                                     provider_message_id, error_message)
                values (:id, :eventType, :masked, :hash, :subject, :status, :provider, :messageId, :error)
                """, new MapSqlParameterSource()
                .addValue("id", UUID.randomUUID())
                .addValue("eventType", truncate(eventType, 50))
                .addValue("masked", truncate(recipientMasked, 160))
                .addValue("hash", recipientHash)
                .addValue("subject", truncate(subject, 200))
                .addValue("status", status)
                .addValue("provider", truncate(provider, 20))
                .addValue("messageId", truncate(providerMessageId, 100))
                .addValue("error", truncate(errorMessage, 300)));
    }

    @Override
    public List<EmailLogResult> latest(final int limit) {
        return jdbc.query("""
                select id, event_type, recipient_masked, subject, status, provider, provider_message_id, error_message, created_at
                from email_notification_logs order by created_at desc limit :limit
                """, Map.of("limit", limit), (rs, rowNum) -> new EmailLogResult(
                rs.getObject("id", UUID.class), rs.getString("event_type"), rs.getString("recipient_masked"),
                rs.getString("subject"), rs.getString("status"), rs.getString("provider"),
                rs.getString("provider_message_id"), rs.getString("error_message"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant()));
    }

    private static String truncate(final String value, final int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
