package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.StudySessionStep;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface StudySessionStepRepository extends CrudRepository<StudySessionStep, Long> {
    @Modifying(flushAutomatically = true)
    @Query(value = """
            with candidates as (
                select c.id, p.next_review, coalesce(p.coef, 0) as coef
                from plan_item i
                join study_day d on d.id = i.study_day_id
                join users u on u.id = d.user_id
                join card c on c.exam_id = i.exam_id
                left join card_progress p on p.card_id = c.id and p.user_id = d.user_id
                where i.id = :itemId and length(trim(c.answer)) > 0
                  and (p.next_review <= d.day or (p.next_review is null and coalesce(p.coef, 0) = 0))
                  and not exists (
                      select 1 from card_answer a
                      where a.user_id = d.user_id and a.card_id = c.id
                        and a.answered_at >= (cast(d.day as timestamp) at time zone u.timezone)
                        and a.answered_at < (cast(d.day + 1 as timestamp) at time zone u.timezone)
                  )
            ), selected as (
                (select id, 'REVIEW' as phase, row_number() over (order by next_review, coef, id) as seq
                 from candidates where next_review is not null order by seq limit :reviewCards)
                union all
                (select id, 'LEARN', row_number() over (order by id) as seq
                 from candidates where next_review is null order by seq limit :newCards)
            ), steps as (
                select id, phase, seq from selected
                union all
                select id, 'MIXED', row_number() over (order by random()) from selected
            )
            insert into study_session_step (plan_item_id, step_number, phase, card_id)
            select :itemId, row_number() over (
                order by case phase when 'REVIEW' then 1 when 'LEARN' then 2 else 3 end, seq
            ), phase, id from steps
            """, nativeQuery = true)
    int generateSteps(Long itemId, int reviewCards, int newCards);

    int countByPlanItem_IdAndPhase(Long planItemId, StudySessionStep.Phase phase);

    @Query("""
            select c from StudySessionStep s join s.card c
            where s.planItem.id = :itemId and s.phase = LEARN and s.stepNumber >= :stepNumber
              and c.exam.id = s.planItem.exam.id and length(trim(c.answer)) > 0
            order by s.stepNumber
            """)
    List<Card> findLearningCards(Long itemId, int stepNumber);

    @Query("""
            select s from StudySessionStep s join fetch s.card c
            where s.planItem.id = :itemId and s.stepNumber >= :stepNumber
              and c.exam.id = :examId and length(trim(c.answer)) > 0
            order by s.stepNumber limit 1
            """)
    Optional<StudySessionStep> findNext(Long itemId, Long examId, int stepNumber);
}
