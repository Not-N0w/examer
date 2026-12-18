package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.CardAnswerDto;
import com.github.not.n0w.examer.model.dto.StudySessionDto;

public interface StudySessionService {
    StudySessionDto startSession(Long examId);
    StudySessionDto getSession(Long examId);
    StudySessionDto learnCard(Long examId, Long stepId);
    StudySessionDto answerCard(Long examId, Long stepId, CardAnswerDto answer);
}
