package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.ExamMapper;
import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.model.dto.ExamPreviewDto;
import com.github.not.n0w.examer.model.dto.ExamPriorityDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import com.github.not.n0w.examer.repository.CardRepository;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.ExamRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import com.github.not.n0w.examer.service.ExamService;
import com.github.not.n0w.examer.service.StudyDayService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
public class ExamServiceImpl implements ExamService {
    private final ExamRepository examRepository;
    private final ExamMemberRepository examMemberRepository;
    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final ExamAccess examAccess;
    private final ExamMapper examMapper;
    private final StudyDayService studyDayService;

    @Override
    @Transactional(readOnly = true)
    public List<ExamDto> getExams() {
        return examMapper.toDtos(examMemberRepository.findActiveByUser(examAccess.currentUserId()));
    }

    @Override
    @Transactional(readOnly = true)
    public ExamDto getExam(Long examId) {
        return examMapper.toDto(examAccess.requireMember(examId));
    }

    @Override
    @Transactional(readOnly = true)
    public ExamPreviewDto previewInvite(String inviteCode) {
        return examMapper.toPreviewDto(requireInvite(inviteCode, examAccess.currentUserId(), false));
    }

    @Override
    public ExamDto joinExam(String inviteCode) {
        Long userId = examAccess.currentUserId();
        requireInvite(inviteCode, userId, true);
        Long examId = examMemberRepository.joinExam(userId, inviteCode);
        studyDayService.generatePlan(userId);
        return getExam(examId);
    }

    private Exam requireInvite(String inviteCode, Long userId, boolean joining) {
        var invite = joining
                ? examRepository.findForUpdateByInviteCode(inviteCode)
                : examRepository.findByInviteCode(inviteCode);
        Exam exam = invite.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid invite code"));
        examMemberRepository.findById(new ExamMemberId(userId, exam.getId())).ifPresent(member -> {
            if (member.isBlocked()) {
                throw new AccessDeniedException("Member is blocked");
            }
            if (joining) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Already a member");
            }
        });
        return exam;
    }

    @Override
    public ExamDto createExam(ExamDto dto) {
        var owner = userRepository.findById(examAccess.currentUserId())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        Exam exam = examRepository.save(examMapper.toEntity(dto, owner));

        ExamMember member = new ExamMember();
        member.setExam(exam);
        member.setUser(owner);
        member.setRole(ExamMember.Role.OWNER);
        member.setPriority(examMemberRepository.getNextPriority(owner.getId()));
        return examMapper.toDto(examMemberRepository.save(member));
    }

    @Override
    public void updatePriorities(List<ExamPriorityDto> priorities) {
        Long userId = examAccess.currentUserId();
        Map<Long, Integer> requested = new HashMap<>();
        for (ExamPriorityDto dto : priorities) {
            if (requested.put(dto.getExamId(), dto.getPriority()) != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate exam ID");
            }
        }

        for (ExamMember member : examMemberRepository.findActiveByUserForUpdate(userId)) {
            Integer priority = requested.remove(member.getId().examId());
            if (priority != null) {
                member.setPriority(priority);
            }
        }
        if (!requested.isEmpty()) {
            throw new AccessDeniedException("Active exam membership required");
        }
        studyDayService.generatePlan(userId);
    }

    @Override
    public ExamDto nextStage(Long examId) {
        ExamMember member = examAccess.lockMember(examId);
        Exam exam = member.getExam();
        if (!member.isOwner()) {
            throw new AccessDeniedException("Only the owner can change the exam stage");
        }

        switch (exam.getStage()) {
            case FILLING -> {
                if (cardRepository.countFilledCards(examId) < 10) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "At least 10 answered cards are required");
                }
                exam.setStage(Exam.Stage.STUDYING);
            }
            case STUDYING -> exam.setStage(Exam.Stage.FINISHED);
            case FINISHED -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam is already finished");
        }
        examMemberRepository.findActiveUserIds(examId).forEach(studyDayService::generatePlan);
        return examMapper.toDto(member);
    }
}
