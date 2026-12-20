package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.CardAnswerDto;
import com.github.not.n0w.examer.model.dto.StudySessionDto;
import com.github.not.n0w.examer.service.StudySessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/exams/{examId}/session")
@RequiredArgsConstructor
public class StudySessionController {
    private final StudySessionService studySessionService;

    @PostMapping
    public StudySessionDto startSession(@PathVariable Long examId) {
        return studySessionService.startSession(examId);
    }

    @GetMapping
    public StudySessionDto getSession(@PathVariable Long examId) {
        return studySessionService.getSession(examId);
    }

    @PostMapping("/{stepId}/learn")
    public StudySessionDto learnCard(@PathVariable Long examId, @PathVariable Long stepId) {
        return studySessionService.advance(examId, stepId, null);
    }

    @PostMapping("/{stepId}/answer")
    public StudySessionDto answerCard(@PathVariable Long examId,
                                      @PathVariable Long stepId,
                                      @Valid @RequestBody CardAnswerDto answer) {
        return studySessionService.advance(examId, stepId, answer);
    }
}
