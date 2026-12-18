package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.CardDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public interface CardService {
    CardDto addCard(@NotNull Long examId, @NotNull @Valid CardDto dto);
    CardDto updateCard(@NotNull Long examId, @NotNull Long cardId, @NotNull @Valid CardDto dto);
    void deleteCard(@NotNull Long examId, @NotNull Long cardId);
}
