package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyReminders {
    private static final String MESSAGE = "На сегодня запланирована подготовка, но вы ещё не начали занятие. "
            + "Откройте календарь в Examer и выберите экзамен, чтобы начать.\n\n"
            + "Отключить напоминания можно в разделе «Мой аккаунт» → «Напоминания по почте».";

    private final NotificationRepository notifications;
    private final MailService mail;
    private final TransactionTemplate transactions;

    @Scheduled(cron = "0 */5 * * * *", zone = "UTC")
    public void sendReminders() {
        if (!mail.isConfigured()) return;
        for (var reminder : notifications.findPendingReminders()) {
            try {
                transactions.executeWithoutResult(status -> {
                    if (notifications.claimReminder(reminder.dayId(), MESSAGE)) {
                        mail.send(reminder.email(), "Examer — пора начать занятие", MESSAGE);
                    }
                });
            } catch (ResponseStatusException e) {
                log.warn("Could not send study reminder for study day {}", reminder.dayId());
            }
        }
    }
}
