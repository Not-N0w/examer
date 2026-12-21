package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.CardAnswer;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface CardAnswerRepository extends CrudRepository<CardAnswer, Long> {
    List<CardAnswer> findByCardIdAndUserIdOrderByAnsweredAtDescIdDesc(Long cardId, Long userId);
}
