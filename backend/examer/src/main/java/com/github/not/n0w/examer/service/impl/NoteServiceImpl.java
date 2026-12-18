package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.NoteMapper;
import com.github.not.n0w.examer.model.dto.NoteDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.Note;
import com.github.not.n0w.examer.repository.NoteRepository;
import com.github.not.n0w.examer.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
@Transactional
@RequiredArgsConstructor
public class NoteServiceImpl implements NoteService {
    private final NoteRepository noteRepository;
    private final NoteMapper noteMapper;
    private final ExamAccess examAccess;

    @Override
    public NoteDto addNote(Long examId, Long cardId, NoteDto dto) {
        ExamMember member = examAccess.requireActiveMember(examId);
        Card card = examAccess.requireCard(examId, cardId);
        Note note = noteMapper.toEntity(dto, card, member.getUser());
        return noteMapper.toDto(noteRepository.save(note));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteDto> getNotes(Long examId, Long cardId) {
        Long userId = examAccess.requireCardReader(examId, cardId);
        return noteRepository.findAllByCard_IdAndUser_IdOrderByCreatedAtDescIdDesc(cardId, userId)
                .stream()
                .map(noteMapper::toDto)
                .toList();
    }

    @Override
    public void deleteNote(Long examId, Long cardId, Long noteId) {
        ExamMember member = examAccess.requireActiveMember(examId);
        Card card = examAccess.requireCard(examId, cardId);
        noteRepository.delete(examAccess.requireLocalNote(noteId, card, member));
    }
}
