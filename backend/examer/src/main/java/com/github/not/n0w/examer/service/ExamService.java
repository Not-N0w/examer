package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.ExamMapper;
import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.model.dto.ExamDto.ExamInput;
import com.github.not.n0w.examer.model.dto.ExamPreviewDto;
import com.github.not.n0w.examer.model.dto.ExamPriorityDto;
import com.github.not.n0w.examer.model.dto.ExamStatsDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import com.github.not.n0w.examer.repository.CardRepository;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.ExamRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
@RequiredArgsConstructor
public class ExamService {
    private final ExamRepository examRepository;
    private final ExamMemberRepository examMemberRepository;
    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final ExamAccess examAccess;
    private final ExamMapper examMapper;
    private final StudyDayService studyDayService;

    public List<ExamDto> getExams() {
        return examList(studyDayService.generatePlan(examAccess.currentUserId()));
    }

    private List<ExamDto> examList(StudyPlan plan) {
        boolean examToday = plan.exams().stream().anyMatch(m -> m.getExam().getExamDate().equals(plan.today()));
        return plan.exams().stream().map(m -> examMapper.toDto(m, examToday)).toList();
    }

    public List<ExamStatsDto> getExamStats(Long examId) {
        Long userId = examAccess.currentUserId();
        var finished = new HashSet<Long>();
        for (var member : studyDayService.generatePlan(userId).exams()) {
            if (member.effectiveStage() == Exam.Stage.FINISHED) finished.add(member.getId().examId());
        }
        return examMemberRepository.getExamStats(userId, examId).stream()
                .map(stats -> finished.contains(stats.examId()) ? stats.finished() : stats)
                .filter(stats -> stats.stage() != Exam.Stage.FILLING)
                .toList();
    }

    public ExamDto getExam(Long examId) {
        var member = examAccess.requireMember(examId);
        studyDayService.generatePlan(member.getId().userId());
        return details(member);
    }

    private ExamDto details(ExamMember member) {
        return examMapper.toDto(member, examAccess.hasExamToday(member));
    }

    @Transactional(readOnly = true)
    public ExamPreviewDto previewInvite(String inviteCode) {
        return examMapper.toPreviewDto(requireInvite(inviteCode, examAccess.currentUserId(), false));
    }

    public ExamDto joinExam(String inviteCode) {
        Long userId = examAccess.currentUserId();
        requireInvite(inviteCode, userId, true);
        return getExam(examMemberRepository.joinExam(userId, inviteCode));
    }

    private Exam requireInvite(String inviteCode, Long userId, boolean joining) {
        Exam exam = examRepository.findByInviteCode(inviteCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid invite code"));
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

    public ExamDto createExam(ExamInput dto) {
        var owner = userRepository.findById(examAccess.currentUserId()).orElseThrow();
        var exam = examRepository.save(examMapper.toEntity(dto, owner));
        examMemberRepository.joinExam(owner.getId(), exam.getInviteCode());
        var membership = examAccess.requireMember(exam.getId());
        membership.setRole(ExamMember.Role.OWNER);
        studyDayService.generatePlan(owner.getId());
        return details(membership);
    }

    public ExamDto updateExam(Long examId, ExamInput dto) {
        ExamMember owner = examAccess.requireOwner(examId);
        Exam exam = owner.getExam();
        examAccess.requireOpenExam(owner);
        exam.setTitle(dto.title());
        if (!exam.getExamDate().equals(dto.examDate())) {
            exam.setExamDate(dto.examDate());
            studyDayService.refreshExamPlans(examId);
        }
        return details(owner);
    }

    public void deleteExam(Long examId) {
        examAccess.requireOwner(examId);
        List<Long> users = examMemberRepository.findActiveUserIds(examId);
        examRepository.deleteById(examId);
        users.forEach(studyDayService::generatePlan);
    }

    public List<ExamDto> resetPriorities() {
        return updatePriorities(List.of());
    }

    public List<ExamDto> updatePriorities(List<ExamPriorityDto> priorities) {
        Long userId = examAccess.currentUserId();
        var user = userRepository.findById(userId).orElseThrow();
        var memberships = examMemberRepository.findByUserIdAndBlockedFalseOrderByExamId(userId);
        Map<Long, Integer> requested = new HashMap<>();
        for (ExamPriorityDto dto : priorities) {
            if (requested.put(dto.examId(), dto.priority()) != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate exam ID");
            }
        }

        for (ExamMember member : memberships) {
            Integer priority = requested.remove(member.getId().examId());
            if (priority != null) {
                member.setPriority(priority);
            }
        }
        if (!requested.isEmpty()) {
            throw new AccessDeniedException("Active exam membership required");
        }
        user.setManualPriorities(!priorities.isEmpty());
        var plan = studyDayService.planAt(user, memberships, user.now());
        userRepository.flush();
        return examList(plan);
    }

    public ExamDto nextStage(Long examId) {
        ExamMember member = examAccess.requireOwner(examId);
        Exam exam = member.getExam();

        switch (member.effectiveStage()) {
            case FILLING -> {
                if (cardRepository.countFilledCards(examId) < 10) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "At least 10 answered cards are required");
                }
                exam.setStage(Exam.Stage.STUDYING);
            }
            case STUDYING -> exam.setStage(Exam.Stage.FINISHED);
            case FINISHED -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam is already finished");
        }
        studyDayService.refreshExamPlans(examId);
        return details(member);
    }
}
