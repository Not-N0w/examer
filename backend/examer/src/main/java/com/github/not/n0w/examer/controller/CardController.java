package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.CardDto;
import com.github.not.n0w.examer.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams/{examId}/cards")
@RequiredArgsConstructor
public class CardController {
    private final CardService cardService;

    @GetMapping
    public List<CardDto> getCards(@PathVariable Long examId, @RequestParam(defaultValue = "") String search) {
        return cardService.getCards(examId, search);
    }

    @GetMapping("/{cardId}")
    public CardDto getCard(@PathVariable Long examId, @PathVariable Long cardId) {
        return cardService.getCard(examId, cardId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardDto addCard(@PathVariable Long examId, @Valid @RequestBody CardDto dto) {
        return cardService.addCard(examId, dto);
    }

    @PatchMapping("/{cardId}")
    public CardDto updateCard(@PathVariable Long examId,
                              @PathVariable Long cardId,
                              @Valid @RequestBody CardDto dto) {
        return cardService.updateCard(examId, cardId, dto);
    }

    @DeleteMapping("/{cardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCard(@PathVariable Long examId, @PathVariable Long cardId) {
        cardService.deleteCard(examId, cardId);
    }
}
