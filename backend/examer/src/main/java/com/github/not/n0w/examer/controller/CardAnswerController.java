package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.CardAnswerDto;
import com.github.not.n0w.examer.model.dto.CardAnswerDto.Grade;
import com.github.not.n0w.examer.model.dto.CardProgressDto;
import com.github.not.n0w.examer.service.CardAnswerService;
import com.github.not.n0w.examer.service.CardProgressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams/{examId}/cards/{cardId}")
@RequiredArgsConstructor
public class CardAnswerController {
    private final CardAnswerService answers;
    private final CardProgressService progress;

    @PostMapping("/answers")
    @ResponseStatus(HttpStatus.CREATED)
    public CardAnswerDto addAnswer(@PathVariable Long examId,
                                   @PathVariable Long cardId,
                                   @Valid @RequestBody Grade request) {
        return answers.addAnswer(examId, cardId, request);
    }

    @GetMapping("/answers")
    public List<CardAnswerDto> getAnswers(@PathVariable Long examId, @PathVariable Long cardId) {
        return answers.getAnswers(examId, cardId);
    }

    @GetMapping("/progress")
    public CardProgressDto getProgress(@PathVariable Long examId, @PathVariable Long cardId) {
        return progress.getProgress(examId, cardId);
    }
}
