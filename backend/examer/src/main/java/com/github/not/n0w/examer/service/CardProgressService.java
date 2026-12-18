package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.CardProgressDto;
import com.github.not.n0w.examer.model.entity.CardAnswer;

public interface CardProgressService {
    CardProgressDto getProgress(Long examId, Long cardId);
    void updateProgress(CardAnswer answer);
}
