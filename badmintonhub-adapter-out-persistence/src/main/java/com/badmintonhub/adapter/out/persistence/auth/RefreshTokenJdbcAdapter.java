package com.badmintonhub.adapter.out.persistence.auth;

import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.port.out.RefreshTokenRepository;
import com.badmintonhub.application.auth.port.out.TokenSubjectResolver;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class RefreshTokenJdbcAdapter implements RefreshTokenRepository, TokenSubjectResolver {

    private final NamedParameterJdbcTemplate jdbc;

    RefreshTokenJdbcAdapter(final NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(final StoredRefreshToken token) {
        jdbc.update("""
                insert into refresh_tokens (id, token_hash, family_id, subject_type, subject_id, expires_at)
                values (:id, :hash, :family, :type, :subject, :expiresAt)
                """, new MapSqlParameterSource()
                .addValue("id", token.id())
                .addValue("hash", token.tokenHash())
                .addValue("family", token.familyId())
                .addValue("type", token.subjectType().name())
                .addValue("subject", token.subjectId())
                .addValue("expiresAt", Timestamp.from(token.expiresAt())));
    }

    @Override
    public Optional<StoredRefreshToken> findByHash(final String tokenHash) {
        return jdbc.query("""
                        select id, token_hash, family_id, subject_type, subject_id, expires_at, revoked_at
                        from refresh_tokens where token_hash = :hash
                        """, Map.of("hash", tokenHash), (rs, rowNum) -> new StoredRefreshToken(
                        rs.getObject("id", UUID.class),
                        rs.getString("token_hash"),
                        rs.getObject("family_id", UUID.class),
                        TokenSubject.SubjectType.valueOf(rs.getString("subject_type")),
                        rs.getObject("subject_id", UUID.class),
                        rs.getObject("expires_at", OffsetDateTime.class).toInstant(),
                        Optional.ofNullable(rs.getObject("revoked_at", OffsetDateTime.class))
                                .map(OffsetDateTime::toInstant)
                                .orElse(null)))
                .stream().findFirst();
    }

    @Override
    public boolean revokeIfActive(final String tokenHash, final UUID replacedBy, final Instant now) {
        return jdbc.update("""
                update refresh_tokens set revoked_at = :now, replaced_by = :replacedBy
                where token_hash = :hash and revoked_at is null
                """, new MapSqlParameterSource().addValue("hash", tokenHash).addValue("replacedBy", replacedBy)
                .addValue("now", Timestamp.from(now))) == 1;
    }

    @Override
    public void revokeFamily(final UUID familyId, final Instant now) {
        jdbc.update("update refresh_tokens set revoked_at = coalesce(revoked_at, :now) where family_id = :family",
                new MapSqlParameterSource().addValue("family", familyId).addValue("now", Timestamp.from(now)));
    }

    @Override
    public List<UUID> findActiveFamilyIds(final TokenSubject.SubjectType subjectType, final UUID subjectId,
                                          final Instant now) {
        return jdbc.query("""
                        select distinct family_id from refresh_tokens
                        where subject_type = :type and subject_id = :subject
                          and revoked_at is null and expires_at > :now
                        """, new MapSqlParameterSource()
                        .addValue("type", subjectType.name())
                        .addValue("subject", subjectId)
                        .addValue("now", Timestamp.from(now)),
                (rs, rowNum) -> rs.getObject("family_id", UUID.class));
    }

    @Override
    public Optional<TokenSubject> resolveActive(final TokenSubject.SubjectType type, final UUID subjectId) {
        if (type == TokenSubject.SubjectType.STAFF) {
            return jdbc.query("select id, username, role from nhanviens where id = :id and status = 'ACTIVE'",
                            Map.of("id", subjectId), (rs, rowNum) -> new TokenSubject(TokenSubject.SubjectType.STAFF,
                                    rs.getObject("id", UUID.class), rs.getString("username"), rs.getString("role")))
                    .stream().findFirst();
        }
        return jdbc.query("""
                                select id, email from customer_accounts
                                where id = :id and status = 'ACTIVE' and email_verified = true
                                """,
                        Map.of("id", subjectId),
                        (rs, rowNum) -> TokenSubject.customer(rs.getObject("id", UUID.class), rs.getString("email")))
                .stream().findFirst();
    }
}
