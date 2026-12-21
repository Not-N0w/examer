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
    private final CardAnswerService cardAnswerService;
    private final CardProgressService cardProgressService;

    @PostMapping("/answers")
    @ResponseStatus(HttpStatus.CREATED)
    public CardAnswerDto addAnswer(@PathVariable Long examId,
                                   @PathVariable Long cardId,
                                   @Valid @RequestBody Grade dto) {
        return cardAnswerService.addAnswer(examId, cardId, dto);
    }

    @GetMapping("/answers")
    public List<CardAnswerDto> getAnswers(@PathVariable Long examId, @PathVariable Long cardId) {
        return cardAnswerService.getAnswers(examId, cardId);
    }

    @GetMapping("/progress")
    public CardProgressDto getProgress(@PathVariable Long examId, @PathVariable Long cardId) {
        return cardProgressService.getProgress(examId, cardId);
    }
}
