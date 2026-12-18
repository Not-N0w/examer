package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.CardAnswerDto;

import java.util.List;

public interface CardAnswerService {
    CardAnswerDto addAnswer(Long examId, Long cardId, CardAnswerDto dto);
    List<CardAnswerDto> getAnswers(Long examId, Long cardId);
}
