package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.ChangeRequestMapper;
import com.github.not.n0w.examer.model.dto.ChangeRequestDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.ChangeRequest;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.repository.ChangeRequestRepository;
import com.github.not.n0w.examer.service.ChangeRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Validated
@Transactional
@RequiredArgsConstructor
public class ChangeRequestServiceImpl implements ChangeRequestService {
    private final ChangeRequestRepository changeRequestRepository;
    private final ChangeRequestMapper changeRequestMapper;
    private final ExamAccess examAccess;

    @Override
    public ChangeRequestDto proposeChangeRequest(Long examId, Long cardId, ChangeRequestDto dto) {
        ExamMember member = examAccess.requireActiveMember(examId);
        requireOpenExam(member.getExam());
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
    public List<ChangeRequestDto> getPendingChangeRequests(Long examId) {
        requireModerator(examId);
        return changeRequestRepository.findAllByCard_Exam_IdAndStatusOrderByCreatedAtAscIdAsc(
                        examId, ChangeRequest.Status.PENDING)
                .stream()
                .map(changeRequestMapper::toDto)
                .toList();
    }

    @Override
    public void applyChangeRequest(Long examId, Long requestId) {
        ExamMember moderator = requireModerator(examId);
        requireOpenExam(moderator.getExam());
        requirePendingRequest(examId, requestId);
        changeRequestRepository.applyChangeRequest(requestId, moderator.getId().userId());
    }

    @Override
    public void rejectChangeRequest(Long examId, Long requestId) {
        ExamMember moderator = requireModerator(examId);
        requirePendingRequest(examId, requestId);
        changeRequestRepository.rejectChangeRequest(requestId, moderator.getId().userId());
    }

    private ExamMember requireModerator(Long examId) {
        ExamMember member = examAccess.requireActiveMember(examId);
        if (member.getRole() != ExamMember.Role.OWNER && member.getRole() != ExamMember.Role.MODERATOR) {
            throw new AccessDeniedException("Only the owner or a moderator can review change requests");
        }
        return member;
    }

    private void requireOpenExam(Exam exam) {
        if (exam.getStage() == Exam.Stage.FINISHED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam is already finished");
        }
    }

    private void requirePendingRequest(Long examId, Long requestId) {
        ChangeRequest request = changeRequestRepository.findByIdAndCard_Exam_Id(requestId, examId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Change request not found in exam"));
        if (request.getStatus() != ChangeRequest.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Change request has already been reviewed");
        }
    }
}
