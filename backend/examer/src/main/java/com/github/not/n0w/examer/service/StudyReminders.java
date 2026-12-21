package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.repository.NotificationRepository.Reminder;
import com.github.not.n0w.examer.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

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
        deliver(notifications.findPendingReminders());
    }

    public record Delivery(int sent, int failed) {}

    public Delivery deliver(List<Reminder> pending) {
        int sent = 0;
        int failed = 0;
        for (var reminder : pending) {
            try {
                if (transactions.execute(status -> send(reminder))) sent++;
            } catch (ResponseStatusException e) {
                log.warn("Could not send study reminder for user {}", reminder.userId());
                failed++;
            }
        }
        return new Delivery(sent, failed);
    }

    private boolean send(Reminder reminder) {
        if (!notifications.claimReminder(reminder, MESSAGE)) return false;
        mail.send(reminder.email(), "Examer — пора начать занятие", MESSAGE);
        return true;
    }
}
