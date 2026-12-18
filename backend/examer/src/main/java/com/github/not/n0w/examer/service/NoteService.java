package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.NoteDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public interface NoteService {
    NoteDto addNote(@NotNull Long examId, @NotNull Long cardId, @NotNull @Valid NoteDto dto);
    List<NoteDto> getNotes(@NotNull Long examId, @NotNull Long cardId);
    void deleteNote(@NotNull Long examId, @NotNull Long cardId, @NotNull Long noteId);
}
