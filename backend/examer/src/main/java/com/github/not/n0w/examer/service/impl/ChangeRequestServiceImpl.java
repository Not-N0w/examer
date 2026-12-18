package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.ChangeRequestMapper;
import com.github.not.n0w.examer.model.dto.ChangeRequestDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.ChangeRequest;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.repository.ChangeRequestRepository;
import com.github.not.n0w.examer.service.ChangeRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class ChangeRequestServiceImpl implements ChangeRequestService {
    private final ChangeRequestRepository changeRequestRepository;
    private final ChangeRequestMapper changeRequestMapper;
    private final ExamAccess examAccess;

    @Override
    public ChangeRequestDto proposeChangeRequest(Long examId, Long cardId, ChangeRequestDto dto) {
        ExamMember member = examAccess.lockMember(examId);
        examAccess.requireOpenExam(member.getExam());
        Card card = examAccess.requireCard(examId, cardId);

        if (dto.getNoteId() != null) {
            var note = examAccess.requireLocalNote(dto.getNoteId(), card, member);
            Long requestId = changeRequestRepository.pushNoteAsChangeRequest(note.getId());
            return changeRequestMapper.toDto(changeRequestRepository.findById(requestId).orElseThrow());
        }

        ChangeRequest request = changeRequestMapper.toEntity(dto, card, member.getUser());
        return changeRequestMapper.toDto(changeRequestRepository.save(request));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChangeRequestDto> getPendingChangeRequests(Long examId) {
        requireModerator(examAccess.requireMember(examId));
        var requests = changeRequestRepository.findByExamAndStatus(examId, ChangeRequest.Status.PENDING);
        return changeRequestMapper.toDtos(requests);
    }

    @Override
    public void applyChangeRequest(Long examId, Long requestId) {
        ExamMember moderator = requireModerator(examAccess.lockMember(examId));
        examAccess.requireOpenExam(moderator.getExam());
        requirePendingRequest(examId, requestId);
        changeRequestRepository.applyChangeRequest(requestId, moderator.getId().userId());
    }

    @Override
    public void rejectChangeRequest(Long examId, Long requestId) {
        ExamMember moderator = requireModerator(examAccess.lockMember(examId));
        requirePendingRequest(examId, requestId);
        changeRequestRepository.rejectChangeRequest(requestId, moderator.getId().userId());
    }

    private ExamMember requireModerator(ExamMember member) {
        if (!member.canModerate()) {
            throw new AccessDeniedException("Only the owner or a moderator can review change requests");
        }
        return member;
    }

    private void requirePendingRequest(Long examId, Long requestId) {
        ChangeRequest request = changeRequestRepository.findByIdAndCard_Exam_Id(requestId, examId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Change request not found in exam"));
        if (request.getStatus() != ChangeRequest.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Change request has already been reviewed");
        }
    }
}
