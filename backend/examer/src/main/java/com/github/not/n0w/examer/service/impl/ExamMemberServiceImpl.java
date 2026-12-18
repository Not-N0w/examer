package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.ExamMemberMapper;
import com.github.not.n0w.examer.model.dto.ExamMemberDto;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.PlanItemRepository;
import com.github.not.n0w.examer.service.ExamMemberService;
import com.github.not.n0w.examer.service.StudyDayService;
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
public class ExamMemberServiceImpl implements ExamMemberService {
    private final ExamMemberRepository examMemberRepository;
    private final CardProgressRepository cardProgressRepository;
    private final PlanItemRepository planItemRepository;
    private final StudyDayService studyDayService;
    private final ExamMemberMapper examMemberMapper;
    private final ExamAccess examAccess;

    @Override
    @Transactional(readOnly = true)
    public List<ExamMemberDto> getMembers(Long examId) {
        Long viewerId = examAccess.requireMember(examId).getId().userId();
        return examMemberMapper.toDtos(examMemberRepository.findVisibleMembers(examId, viewerId));
    }

    @Override
    public void setModerator(Long examId, Long userId, boolean moderator) {
        ExamMember member = requireManagedMember(examId, userId);
        if (moderator && member.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Member is blocked");
        }
        member.setRole(moderator ? ExamMember.Role.MODERATOR : ExamMember.Role.MEMBER);
    }

    @Override
    public void setBlocked(Long examId, Long userId, boolean blocked) {
        ExamMember member = requireManagedMember(examId, userId);
        if (member.isBlocked() == blocked) {
            return;
        }
        member.setBlocked(blocked);
        if (blocked) {
            planItemRepository.deleteUpcomingForMember(examId, userId);
        } else {
            cardProgressRepository.initializeForMember(examId, userId);
        }
        studyDayService.generatePlan(userId);
    }

    @Override
    public void leaveExam(Long examId) {
        ExamMember member = examAccess.lockMember(examId);
        Long userId = member.getId().userId();
        if (member.getRole() == ExamMember.Role.OWNER || member.getExam().getOwner().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The owner cannot leave the exam");
        }
        planItemRepository.deleteUpcomingForMember(examId, userId);
        examMemberRepository.delete(member);
        studyDayService.generatePlan(userId);
    }

    private ExamMember requireManagedMember(Long examId, Long userId) {
        ExamMember owner = examAccess.lockMember(examId);
        if (!owner.isOwner()) {
            throw new AccessDeniedException("Only the owner can manage members");
        }
        if (owner.getId().userId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot change the owner");
        }
        return examMemberRepository.findMemberForUpdate(new ExamMemberId(userId, examId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));
    }
}
