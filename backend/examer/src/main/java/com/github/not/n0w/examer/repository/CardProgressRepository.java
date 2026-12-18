package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.CardProgress;
import com.github.not.n0w.examer.model.entity.CardProgressId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

@RepositoryRestResource(exported = false)
public interface CardProgressRepository extends CrudRepository<CardProgress, CardProgressId> {
    @Modifying
    @Query(value = """
            insert into card_progress (user_id, card_id)
            select user_id, :cardId from exam_member
            where exam_id = :examId and not is_blocked
            """, nativeQuery = true)
    void initializeForCard(@Param("examId") Long examId, @Param("cardId") Long cardId);

    @Modifying
    @Query(value = "update card_progress set coef = 0, next_review = null where card_id = :cardId",
            nativeQuery = true)
    void resetForCard(@Param("cardId") Long cardId);
}
