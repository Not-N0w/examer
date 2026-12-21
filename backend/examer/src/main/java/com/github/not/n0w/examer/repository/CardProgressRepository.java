package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.dto.CardStatsDto;
import com.github.not.n0w.examer.model.entity.CardProgress;
import com.github.not.n0w.examer.model.entity.CardProgressId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface CardProgressRepository extends CrudRepository<CardProgress, CardProgressId> {
    @Query("""
            select new com.github.not.n0w.examer.model.dto.CardStatsDto(
                c.id, c.question, count(a.id), avg(a.grade), coalesce(p.coef, 0), p.nextReview)
            from Card c
            left join CardProgress p on p.card = c and p.id.userId = :userId
            left join CardAnswer a on a.card = c and a.user.id = :userId
            where c.exam.id = :examId and length(trim(c.answer)) > 0
            group by c.id, c.question, p.coef, p.nextReview
            order by c.id
            """)
    List<CardStatsDto> getCardStats(Long userId, Long examId);

    interface StudyCard {
        Long getId();
        int getMinutes();
        BigDecimal getCoef();
        LocalDate getNextReview();
        boolean getInSession();
    }

    @Query(value = """
            select c.id, c.minutes_to_learn as minutes, coalesce(p.coef, 0) as coef,
                   p.next_review as "nextReview",
                   exists (
                       select 1 from study_day d join plan_item i on i.study_day_id = d.id
                       join study_session_step s on s.plan_item_id = i.id
                       where d.user_id = :userId and d.day = :today and i.exam_id = :examId
                         and not i.is_done and s.phase = 'MIXED' and s.step_number >= i.session_step
                         and s.card_id = c.id
                   ) as "inSession"
            from card c
            left join card_progress p on p.card_id = c.id and p.user_id = :userId
            where c.exam_id = :examId and length(trim(c.answer)) > 0
            order by c.id
            """, nativeQuery = true)
    List<StudyCard> getStudyCards(Long userId, Long examId, LocalDate today);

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
