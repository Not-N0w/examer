package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.repository.EmailVerificationRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
    private final EmailVerificationRepository codes;
    private final MailService mail;
    private final PasswordEncoder encoder;
    private final UserRepository users;

    @Transactional
    public void sendRegistrationCode(String login, String email) {
        if (users.existsByLoginOrEmailIgnoreCase(login, email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Login or email is already in use");
        }
        sendCode(email, null);
    }

    @Transactional
    public void sendCode(String email, Long userId) {
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        if (!codes.storeCode(email.toLowerCase(Locale.ROOT), userId, encoder.encode(code))) {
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
        var hash = codes.takeAttempt(address, userId);
        if (hash.isEmpty() || !encoder.matches(code, hash.get())) {
            throw new ResponseStatusException(HttpStatus.valueOf(422), "Invalid or expired code");
        }
        codes.delete(address);
    }

    @Scheduled(cron = "0 0 * * * *")
    public void clearExpiredCodes() {
        codes.deleteExpired();
    }
}
