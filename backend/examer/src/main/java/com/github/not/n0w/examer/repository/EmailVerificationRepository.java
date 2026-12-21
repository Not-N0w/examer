package com.github.not.n0w.examer.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class EmailVerificationRepository {
    private final JdbcTemplate db;

    public boolean storeCode(String email, Long userId, String hash) {
        return db.update("""
                insert into email_verification (email, user_id, code_hash) values (?, ?, ?)
                on conflict (email) do update set code_hash = excluded.code_hash,
                    user_id = excluded.user_id, sent_at = now(), attempts_left = 5
                where email_verification.sent_at <= now() - interval '1 minute'
                """, email, userId, hash) == 1;
    }

    public Optional<String> takeAttempt(String email, Long userId) {
        return db.queryForList("""
                update email_verification set attempts_left = attempts_left - 1
                where email = ? and user_id is not distinct from cast(? as bigint)
                  and attempts_left > 0 and sent_at > now() - interval '10 minutes'
                returning code_hash
                """, String.class, email, userId).stream().findFirst();
    }

    public void delete(String email) {
        db.update("delete from email_verification where email = ?", email);
    }

    public void deleteExpired() {
        db.update("delete from email_verification where sent_at <= now() - interval '10 minutes'");
    }
}
