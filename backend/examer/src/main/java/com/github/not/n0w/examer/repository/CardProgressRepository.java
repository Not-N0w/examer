package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.CardProgress;
import com.github.not.n0w.examer.model.entity.CardProgressId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CardProgressRepository extends CrudRepository<CardProgress, CardProgressId> {
    interface PlanStats {
        int getNewTotal();
        int getReviewTotal();
        int getDueToday();
        int getStudyDays();
        int getMinutesPerCard();
    }

    @Query(value = """
            with schedule as (
                select e.id, e.exam_date, user_today(:userId) as today, u.timezone
                from exam e
                join exam_member m on m.exam_id = e.id
                join users u on u.id = m.user_id
                where e.id = :examId and m.user_id = :userId and not m.is_blocked
                  and e.stage = 'STUDYING'
            )
            select count(*) filter (where p.next_review is null) as "newTotal",
                   count(p.next_review) as "reviewTotal",
                   count(*) filter (where p.next_review <= s.today) as "dueToday",
                   s.exam_date - s.today - (
                       select count(*) from study_day d
                       where d.user_id = :userId and d.status = 'DAY_OFF'
                         and d.day > s.today and d.day < s.exam_date
                   ) as "studyDays",
                   ceil(avg(c.minutes_to_learn)) as "minutesPerCard"
            from schedule s
            join card c on c.exam_id = s.id
            left join card_progress p on p.card_id = c.id and p.user_id = :userId
            where s.today < s.exam_date and length(trim(c.answer)) > 0
              and (p.next_review < s.exam_date or (p.next_review is null and coalesce(p.coef, 0) = 0))
              and (p.next_review > s.today or not exists (
                  select 1 from card_answer a
                  where a.user_id = :userId and a.card_id = c.id
                    and a.answered_at >= (cast(s.today as timestamp) at time zone s.timezone)
                    and a.answered_at < (cast(s.today + 1 as timestamp) at time zone s.timezone)
              ))
              and not exists (
                  select 1 from study_day d
                  where d.user_id = :userId and d.day = s.today and d.status <> 'PLANNED'
              )
            group by s.exam_date, s.today
            """, nativeQuery = true)
    Optional<PlanStats> getPlanStats(Long userId, Long examId);

    interface CalendarStats {
        Long getExamId();
        LocalDate getExamDate();
        LocalDate getStartDay();
        LocalDate getNextReview();
        int getCards();
        long getMinutes();
    }

    @Query(value = """
            select e.id as "examId", e.exam_date as "examDate", p.next_review as "nextReview",
                   case when i.is_done or d.status in ('DONE', 'MISSED') then d.day + 1 else :today end as "startDay",
                   count(*) as cards, sum(c.minutes_to_learn) as minutes
            from exam_member m
            join exam e on e.id = m.exam_id
            join card c on c.exam_id = e.id
            left join card_progress p on p.card_id = c.id and p.user_id = m.user_id
            left join study_day d on d.user_id = m.user_id and d.day = :today
            left join plan_item i on i.study_day_id = d.id and i.exam_id = e.id
            where m.user_id = :userId and not m.is_blocked and e.stage = 'STUDYING'
              and e.exam_date > :today and length(trim(c.answer)) > 0
              and (p.next_review < e.exam_date or (p.next_review is null and coalesce(p.coef, 0) = 0))
            group by m.priority, e.exam_date, e.id, p.next_review, i.is_done, d.day, d.status
            order by m.priority, e.exam_date, e.id
            """, nativeQuery = true)
    List<CalendarStats> getCalendarStats(Long userId, LocalDate today);

    @Modifying
    @Query(value = """
            insert into card_progress (user_id, card_id)
            select user_id, :cardId from exam_member
            where exam_id = :examId and not is_blocked
            """, nativeQuery = true)
    void initializeForCard(Long examId, Long cardId);

    @Modifying
    @Query(value = """
            insert into card_progress (user_id, card_id)
            select :userId, id from card where exam_id = :examId
            on conflict (user_id, card_id) do nothing
            """, nativeQuery = true)
    void initializeForMember(Long examId, Long userId);

    @Modifying
    @Query(value = "update card_progress set coef = 0, next_review = null where card_id = :cardId",
            nativeQuery = true)
    void resetForCard(Long cardId);
}
