package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.NoteMapper;
import com.github.not.n0w.examer.model.dto.NoteDto;
import com.github.not.n0w.examer.model.dto.NoteDto.NoteInput;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.Note;
import com.github.not.n0w.examer.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
@RequiredArgsConstructor
public class NoteService {
    private final NoteRepository noteRepository;
    private final NoteMapper noteMapper;
    private final ExamAccess examAccess;

    public NoteDto addNote(Long examId, Long cardId, NoteInput dto) {
        ExamMember member = examAccess.requireMember(examId);
        Card card = examAccess.requireCard(examId, cardId);
        Note note = noteMapper.toEntity(dto, card, member.getUser());
        return noteMapper.toDto(noteRepository.save(note));
    }

    @Transactional(readOnly = true)
    public List<NoteDto> getNotes(Long examId, Long cardId) {
        Long userId = examAccess.requireCardReader(examId, cardId).getId().userId();
        return noteMapper.toDtos(noteRepository.findByCardIdAndUserIdOrderByCreatedAtDescIdDesc(cardId, userId));
    }

    public void deleteNote(Long examId, Long cardId, Long noteId) {
        ExamMember member = examAccess.requireMember(examId);
        Card card = examAccess.requireCard(examId, cardId);
        noteRepository.delete(examAccess.requireLocalNote(noteId, card, member));
    }
}
