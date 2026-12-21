package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.CardDto;
import com.github.not.n0w.examer.model.dto.CardDto.CardInput;
import com.github.not.n0w.examer.model.dto.CardStatsDto;
import com.github.not.n0w.examer.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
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

    @PostMapping("/import")
    public int importQuestions(@PathVariable Long examId, @RequestParam MultipartFile file) throws IOException {
        return cardService.importQuestions(examId, new String(file.getBytes(), StandardCharsets.UTF_8));
    }

    @GetMapping(value = "/export", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<byte[]> exportCards(@PathVariable Long examId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=exam-" + examId + ".txt")
                .body(cardService.exportCards(examId).getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/stats")
    public List<CardStatsDto> getCardStats(@PathVariable Long examId) {
        return cardService.getCardStats(examId);
    }

    @GetMapping("/{cardId}")
    public CardDto getCard(@PathVariable Long examId, @PathVariable Long cardId) {
        return cardService.getCard(examId, cardId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardDto addCard(@PathVariable Long examId, @Valid @RequestBody CardInput dto) {
        return cardService.addCard(examId, dto);
    }

    @PatchMapping("/{cardId}")
    public CardDto updateCard(@PathVariable Long examId,
                              @PathVariable Long cardId,
                              @Valid @RequestBody CardInput dto) {
        return cardService.updateCard(examId, cardId, dto);
    }

    @DeleteMapping("/{cardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCard(@PathVariable Long examId, @PathVariable Long cardId) {
        cardService.deleteCard(examId, cardId);
    }
}
