package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.NoteDto;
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
    private final NoteService noteService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteDto addNote(@PathVariable("examId") Long examId,
                           @PathVariable("cardId") Long cardId,
                           @Valid @RequestBody NoteDto dto) {
        return noteService.addNote(examId, cardId, dto);
    }

    @GetMapping
    public List<NoteDto> getNotes(@PathVariable("examId") Long examId, @PathVariable("cardId") Long cardId) {
        return noteService.getNotes(examId, cardId);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(@PathVariable("examId") Long examId,
                           @PathVariable("cardId") Long cardId,
                           @PathVariable("noteId") Long noteId) {
        noteService.deleteNote(examId, cardId, noteId);
    }
}
