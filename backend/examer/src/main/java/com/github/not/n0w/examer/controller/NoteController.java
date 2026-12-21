package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.NoteDto;
import com.github.not.n0w.examer.model.dto.NoteDto.NoteInput;
import com.github.not.n0w.examer.service.NoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams/{examId}/cards/{cardId}/notes")
@RequiredArgsConstructor
public class NoteController {
    private final NoteService notes;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteDto addNote(@PathVariable Long examId,
                           @PathVariable Long cardId,
                           @Valid @RequestBody NoteInput request) {
        return notes.addNote(examId, cardId, request);
    }

    @GetMapping
    public List<NoteDto> getNotes(@PathVariable Long examId, @PathVariable Long cardId) {
        return notes.getNotes(examId, cardId);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(@PathVariable Long examId, @PathVariable Long cardId, @PathVariable Long noteId) {
        notes.deleteNote(examId, cardId, noteId);
    }
}
