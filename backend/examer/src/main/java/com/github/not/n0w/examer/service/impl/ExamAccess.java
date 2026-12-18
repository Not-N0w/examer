package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import com.github.not.n0w.examer.model.entity.Note;
import com.github.not.n0w.examer.repository.CardRepository;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
class ExamAccess {
    private final ExamMemberRepository examMemberRepository;
    private final CardRepository cardRepository;
    private final NoteRepository noteRepository;

    Long currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDto user)
                || user.getId() == null) {
            throw new AuthenticationCredentialsNotFoundException("Authentication required");
        }
        return user.getId();
    }

    ExamMember requireMember(Long examId) {
        var id = new ExamMemberId(currentUserId(), examId);
        return examMemberRepository.findByIdAndBlockedFalse(id)
                .orElseThrow(() -> new AccessDeniedException("Active exam membership required"));
    }

    ExamMember lockMember(Long examId) {
        var id = new ExamMemberId(currentUserId(), examId);
        return examMemberRepository.findActiveMemberForUpdate(id)
                .orElseThrow(() -> new AccessDeniedException("Active exam membership required"));
    }

    void requireOpenExam(Exam exam) {
        if (exam.getStage() == Exam.Stage.FINISHED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam is already finished");
        }
    }

    Long requireCardReader(Long examId, Long cardId) {
        Long userId = requireMember(examId).getId().userId();
        if (!cardRepository.existsByIdAndExam_Id(cardId, examId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found in exam");
        }
        return userId;
    }

    Card requireCard(Long examId, Long cardId) {
        return cardRepository.findForUpdateByIdAndExam_Id(cardId, examId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found in exam"));
    }

    Note requireLocalNote(Long noteId, Card card, ExamMember member) {
        Note note = noteRepository.findByIdAndCard_IdAndUser_Id(noteId, card.getId(), member.getId().userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
        if (note.getStatus() != Note.Status.LOCAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Note is not local");
        }
        return note;
    }
}
