package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {
    private final SecureRandom random = new SecureRandom();
    private final JdbcTemplate db;
    private final MailService mail;
    private final PasswordEncoder encoder;
    private final UserRepository users;

    @Transactional
    public void sendRegistrationCode(String login, String email) {
        if (users.existsByLoginOrEmailIgnoreCase(login, email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Login or email is already in use");
        }
        sendCode(email.toLowerCase(Locale.ROOT), null);
    }

    @Transactional
    public void sendCode(String email, Long userId) {
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        int changed = db.update("""
                insert into email_verification (email, user_id, code_hash) values (?, ?, ?)
                on conflict (email) do update set code_hash = excluded.code_hash,
                    user_id = excluded.user_id, sent_at = now(), attempts_left = 5
                where email_verification.sent_at <= now() - interval '1 minute'
                """, email.toLowerCase(Locale.ROOT), userId, encoder.encode(code));
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Wait a minute before resending");
        }
        mail.send(email, "Подтверждение почты в Examer", """
                Ваш код подтверждения в Examer — %s.

                Код действует 10 минут. Никому его не сообщайте.
                Если вы не запрашивали код, просто проигнорируйте это письмо.
                """.formatted(code));
    }

    @Transactional(propagation = Propagation.MANDATORY, noRollbackFor = ResponseStatusException.class)
    public void consume(String email, Long userId, String code) {
        String address = email.toLowerCase(Locale.ROOT);
        var hashes = db.queryForList("""
                update email_verification set attempts_left = attempts_left - 1
                where email = ? and user_id is not distinct from cast(? as bigint)
                  and attempts_left > 0 and sent_at > now() - interval '10 minutes'
                returning code_hash
                """, String.class, address, userId);
        if (hashes.isEmpty() || !encoder.matches(code, hashes.getFirst())) {
            throw new ResponseStatusException(HttpStatus.valueOf(422), "Invalid or expired code");
        }
        db.update("delete from email_verification where email = ?", address);
    }

    @Scheduled(cron = "0 0 * * * *")
    public void clearExpiredCodes() {
        db.update("delete from email_verification where sent_at <= now() - interval '10 minutes'");
    }
}
