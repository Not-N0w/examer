package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.CardDto;
import com.github.not.n0w.examer.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/exams/{examId}/cards")
@RequiredArgsConstructor
public class CardController {
    private final CardService cardService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardDto addCard(@PathVariable("examId") Long examId, @Valid @RequestBody CardDto dto) {
        return cardService.addCard(examId, dto);
    }

    @PatchMapping("/{cardId}")
    public CardDto updateCard(@PathVariable("examId") Long examId,
                              @PathVariable("cardId") Long cardId,
                              @Valid @RequestBody CardDto dto) {
        return cardService.updateCard(examId, cardId, dto);
    }

    @DeleteMapping("/{cardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCard(@PathVariable("examId") Long examId, @PathVariable("cardId") Long cardId) {
        cardService.deleteCard(examId, cardId);
    }
}
