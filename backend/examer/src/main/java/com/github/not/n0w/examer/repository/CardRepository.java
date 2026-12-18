package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Card;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface CardRepository extends CrudRepository<Card, Long> {
    boolean existsByIdAndExam_Id(Long id, Long examId);

    @Query("""
            select c from Card c
            where c.exam.id = :examId and (
                :search = '' or locate(lower(:search), lower(c.question)) > 0
                or locate(lower(:search), lower(c.answer)) > 0
            )
            order by c.id
            """)
    List<Card> findCards(Long examId, String search);

    Optional<Card> findByIdAndExam_Id(Long id, Long examId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Card> findForUpdateByIdAndExam_Id(Long id, Long examId);

    @Query("select count(c) from Card c where c.exam.id = :examId and length(trim(c.answer)) > 0")
    long countFilledCards(Long examId);
}
