package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.CardAnswer;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface CardAnswerRepository extends CrudRepository<CardAnswer, Long> {
    @Query("""
            select a from CardAnswer a where a.card.id = :cardId and a.user.id = :userId
            order by a.answeredAt desc, a.id desc
            """)
    List<CardAnswer> findHistory(Long cardId, Long userId);
}
