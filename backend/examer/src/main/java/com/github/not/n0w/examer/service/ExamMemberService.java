package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.ExamMemberMapper;
import com.github.not.n0w.examer.model.dto.ExamMemberDto;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.ExamRepository;
import com.github.not.n0w.examer.repository.PlanItemRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
@RequiredArgsConstructor
public class ExamMemberService {
    private final UserRepository userRepository;
    private final AvatarService avatars;
    private final ExamRepository examRepository;
    private final ExamMemberRepository examMemberRepository;
    private final CardProgressRepository cardProgressRepository;
    private final PlanItemRepository planItemRepository;
    private final StudyDayService studyDayService;
    private final ExamMemberMapper examMemberMapper;
    private final ExamAccess examAccess;

    @Transactional(readOnly = true)
    public List<ExamMemberDto> getMembers(Long examId) {
        boolean owner = examAccess.requireMember(examId).isOwner();
        var members = examMemberRepository.findByExamIdOrderByJoinedAtAscUserIdAsc(examId);
        return examMemberMapper.toDtos(members.stream().filter(m -> owner || !m.isBlocked()).toList());
    }

    public void setModerator(Long examId, Long userId, boolean moderator) {
        ExamMember member = requireManagedMember(examId, userId);
        if (moderator && member.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Member is blocked");
        }
        member.setRole(moderator ? ExamMember.Role.MODERATOR : ExamMember.Role.MEMBER);
    }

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

    public void leaveExam(Long examId) {
        ExamMember member = examAccess.requireMember(examId);
        Long userId = member.getId().userId();
        planItemRepository.deleteUpcomingForMember(examId, userId);
        removeMember(member);
        studyDayService.generatePlan(userId);
    }

    public void deleteAccount() {
        Long userId = examAccess.currentUserId();
        examMemberRepository.findByUserIdAndBlockedFalseOrderByExamId(userId).forEach(this::removeMember);
        examRepository.flush();
        avatars.remove();
        userRepository.deleteById(userId);
    }

    private void removeMember(ExamMember member) {
        if (member.isOwner()) {
            var exam = member.getExam();
            var successor = examMemberRepository.findSuccessor(exam.getId(), member.getId().userId());
            if (successor.isEmpty()) {
                examRepository.deleteById(exam.getId());
                return;
            }
            exam.setOwner(successor.get().getUser());
            examRepository.flush();
            successor.get().setRole(ExamMember.Role.OWNER);
            examMemberRepository.findActiveUserIds(exam.getId()).stream()
                    .filter(id -> !id.equals(member.getId().userId()))
                    .forEach(studyDayService::generatePlan);
        }
        examMemberRepository.delete(member);
    }

    private ExamMember requireManagedMember(Long examId, Long userId) {
        ExamMember owner = examAccess.requireOwner(examId);
        if (owner.getId().userId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot change the owner");
        }
        return examMemberRepository.findById(new ExamMemberId(userId, examId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));
    }
}
