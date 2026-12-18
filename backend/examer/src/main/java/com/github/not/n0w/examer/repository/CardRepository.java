package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Card;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.Optional;

@RepositoryRestResource(exported = false)
public interface CardRepository extends CrudRepository<Card, Long> {
    boolean existsByIdAndExam_Id(Long id, Long examId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Card> findByIdAndExam_Id(Long id, Long examId);

    @Query("select count(c) from Card c where c.exam.id = :examId and length(trim(c.answer)) > 0")
    long countFilledCards(@Param("examId") Long examId);
}
