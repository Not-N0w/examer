package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.CardDto;

import java.util.List;

public interface CardService {
    List<CardDto> getCards(Long examId, String search);
    CardDto getCard(Long examId, Long cardId);
    CardDto addCard(Long examId, CardDto dto);
    CardDto updateCard(Long examId, Long cardId, CardDto dto);
    void deleteCard(Long examId, Long cardId);
}
