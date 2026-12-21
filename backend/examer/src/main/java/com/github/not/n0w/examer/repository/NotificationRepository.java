package com.github.not.n0w.examer.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class NotificationRepository {
    private final JdbcTemplate db;
    private static final String PENDING = """
            from users u join study_day d on d.user_id = u.id
            cross join lateral (select now() + u.time_offset_ms * interval '1 millisecond' as moment) a
            where u.reminders_enabled and u.email_verified and d.status = 'PLANNED'
              and d.day = cast(a.moment at time zone u.timezone as date)
              and cast(a.moment at time zone u.timezone as time) >= time '15:00'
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
                    and a.moment < ((e.exam_date + time '22:00') at time zone owner_user.timezone)
              )
            """;

    public record Reminder(long userId, String email, Instant at) {}

    public List<Reminder> findPendingReminders() {
        return db.query("select u.id, u.email " + PENDING,
                (row, index) -> new Reminder(row.getLong("id"), row.getString("email"), null));
    }

    public boolean claimReminder(Reminder reminder, String message) {
        if (reminder.at() != null) {
            var at = Timestamp.from(reminder.at());
            return db.update("""
                    insert into notification (user_id, type, text, reminder_day, created_at)
                    select id, 'REMINDER', ?, (cast(? as timestamptz) at time zone timezone)::date, ?
                    from users where id = ? and email = ? and reminders_enabled and email_verified
                      and now() + time_offset_ms * interval '1 millisecond' >= ?
                    for update on conflict do nothing
                    """, message, at, at, reminder.userId(), reminder.email(), at) == 1;
        }
        return db.update("""
                insert into notification (user_id, type, text, reminder_day, created_at)
                select u.id, 'REMINDER', ?, d.day, a.moment
                """ + PENDING + " and u.id = ? and u.email = ? for update of u on conflict do nothing",
                message, reminder.userId(), reminder.email()) == 1;
    }
}
