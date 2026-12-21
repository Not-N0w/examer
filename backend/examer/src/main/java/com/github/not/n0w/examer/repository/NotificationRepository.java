package com.github.not.n0w.examer.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class NotificationRepository {
    private final JdbcTemplate db;
    private static final String PENDING = """
            from users u join study_day d on d.user_id = u.id
            where u.reminders_enabled and u.email_verified and d.status = 'PLANNED'
              and d.day = cast(now() at time zone u.timezone as date)
              and cast(now() at time zone u.timezone as time) >= time '15:00'
              and not exists (select 1 from notification n where n.user_id = u.id
                              and n.type = 'REMINDER' and n.reminder_day = d.day)
              and not exists (select 1 from plan_item i where i.study_day_id = d.id
                              and (i.is_done or i.session_step is not null))
              and exists (
                  select 1 from plan_item i
                  join exam e on e.id = i.exam_id
                  join users owner_user on owner_user.id = e.owner_id
                  join exam_member m on m.exam_id = e.id and m.user_id = u.id
                  where i.study_day_id = d.id and not m.is_blocked and e.stage = 'STUDYING'
                    and i.new_cards + i.review_cards > 0
                    and now() < ((e.exam_date + time '22:00') at time zone owner_user.timezone)
              )
            """;

    public record Reminder(long dayId, String email) {}

    public List<Reminder> findPendingReminders() {
        return db.query("select d.id, u.email " + PENDING,
                (row, index) -> new Reminder(row.getLong("id"), row.getString("email")));
    }

    public boolean claimReminder(long dayId, String message) {
        return db.update("""
                insert into notification (user_id, type, text, reminder_day)
                select u.id, 'REMINDER', ?, d.day
                """ + PENDING + " and d.id = ? for update of u skip locked on conflict do nothing", message, dayId) == 1;
    }
}
