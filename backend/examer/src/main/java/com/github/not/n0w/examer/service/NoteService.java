package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.NoteDto;

import java.util.List;

public interface NoteService {
    NoteDto addNote(Long examId, Long cardId, NoteDto dto);
    List<NoteDto> getNotes(Long examId, Long cardId);
    void deleteNote(Long examId, Long cardId, Long noteId);
}
