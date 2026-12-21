package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.ChangeRequestMapper;
import com.github.not.n0w.examer.model.dto.ChangeRequestDto;
import com.github.not.n0w.examer.model.dto.ChangeRequestDto.Proposal;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.ChangeRequest;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.repository.ChangeRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
@RequiredArgsConstructor
public class ChangeRequestService {
    private final ChangeRequestRepository changeRequestRepository;
    private final ChangeRequestMapper changeRequestMapper;
    private final ExamAccess examAccess;

    public ChangeRequestDto proposeChangeRequest(Long examId, Long cardId, Proposal dto) {
        ExamMember member = examAccess.requireMember(examId);
        examAccess.requireOpenExam(member);
        Card card = examAccess.requireCard(examId, cardId);

        if (dto.noteId() != null) {
            var note = examAccess.requireLocalNote(dto.noteId(), card, member);
            Long requestId = changeRequestRepository.pushNoteAsChangeRequest(note.getId());
            return changeRequestMapper.toDto(changeRequestRepository.findById(requestId).orElseThrow());
        }

        ChangeRequest request = changeRequestMapper.toEntity(dto, card, member.getUser());
        request.setOriginalAnswer(Objects.toString(card.getAnswer(), ""));
        return changeRequestMapper.toDto(changeRequestRepository.save(request));
    }

    @Transactional(readOnly = true)
    public List<ChangeRequestDto> getPendingChangeRequests(Long examId) {
        requireModerator(examAccess.requireMember(examId));
        var requests = changeRequestRepository.findByCardExamIdAndStatusOrderByCreatedAtAscIdAsc(examId, ChangeRequest.Status.PENDING);
        return changeRequestMapper.toDtos(requests);
    }

    public void review(Long examId, Long requestId, boolean accept) {
        var moderator = requireModerator(examAccess.requireMember(examId));
        if (accept) examAccess.requireOpenExam(moderator);
        var request = requirePendingRequest(examId, requestId);
        String original = request.getOriginalAnswer();
        if (accept && original != null && !original.equals(Objects.toString(request.getCard().getAnswer(), ""))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The answer has changed");
        }
        changeRequestRepository.review(requestId, moderator.getId().userId(), accept);
    }

    private ExamMember requireModerator(ExamMember member) {
        if (!member.canModerate()) {
            throw new AccessDeniedException("Only the owner or a moderator can review change requests");
        }
        return member;
    }

    private ChangeRequest requirePendingRequest(Long examId, Long requestId) {
        ChangeRequest request = changeRequestRepository.findByIdAndCardExamId(requestId, examId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Change request not found in exam"));
        if (request.getStatus() != ChangeRequest.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Change request has already been reviewed");
        }
        return request;
    }
}
