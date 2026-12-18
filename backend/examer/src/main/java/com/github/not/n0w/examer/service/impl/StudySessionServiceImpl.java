package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.mapper.StudySessionMapper;
import com.github.not.n0w.examer.model.dto.CardAnswerDto;
import com.github.not.n0w.examer.model.dto.StudySessionDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.model.entity.StudyDay;
import com.github.not.n0w.examer.model.entity.StudySessionStep;
import com.github.not.n0w.examer.repository.PlanItemRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import com.github.not.n0w.examer.repository.StudySessionStepRepository;
import com.github.not.n0w.examer.service.CardAnswerService;
import com.github.not.n0w.examer.service.StudyDayService;
import com.github.not.n0w.examer.service.StudySessionGenerationService;
import com.github.not.n0w.examer.service.StudySessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class StudySessionServiceImpl implements StudySessionService {
    private final ExamAccess examAccess;
    private final StudyDayRepository studyDayRepository;
    private final PlanItemRepository planItemRepository;
    private final StudySessionStepRepository stepRepository;
    private final StudyDayService studyDayService;
    private final StudySessionGenerationService generationService;
    private final CardAnswerService cardAnswerService;
    private final StudySessionMapper sessionMapper;

    @Override
    public StudySessionDto startSession(Long examId) {
        Long userId = examAccess.currentUserId();
        LocalDate today = studyDayRepository.getToday(userId);
        if (!planItemRepository.existsByStudyDay_User_IdAndStudyDay_DayAndExam_Id(userId, today, examId)) {
            examAccess.requireMember(examId);
            studyDayService.generatePlan(userId);
        }
        PlanItem item = lockPlan(examId, userId, today);
        generationService.generateSession(item);
        return nextStep(item);
    }

    @Override
    @Transactional(readOnly = true)
    public StudySessionDto getSession(Long examId) {
        Long userId = examAccess.requireMember(examId).getId().userId();
        LocalDate today = studyDayRepository.getToday(userId);
        PlanItem item = planItemRepository.findSession(userId, examId, today)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No session for today"));
        requireStudyStage(item.getExam(), today);
        return sessionMapper.toDto(item, item.isDone() ? null : currentStep(item));
    }

    @Override
    public StudySessionDto learnCard(Long examId, Long stepId) {
        return advance(examId, stepId, null);
    }

    @Override
    public StudySessionDto answerCard(Long examId, Long stepId, CardAnswerDto answer) {
        return advance(examId, stepId, answer);
    }

    private StudySessionDto advance(Long examId, Long stepId, CardAnswerDto answer) {
        Long userId = examAccess.currentUserId();
        PlanItem item = lockPlan(examId, userId, studyDayRepository.getToday(userId));
        StudySessionStep step = currentStep(item);
        if (!step.getId().equals(stepId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unexpected session step");
        }
        boolean needsGrade = step.getPhase() != StudySessionStep.Phase.LEARN;
        boolean hasGrade = answer != null;
        if (needsGrade != hasGrade) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid action for this phase");
        }
        if (hasGrade) {
            cardAnswerService.addAnswer(examId, step.getCard().getId(), answer);
        }
        item.setSessionStep(step.getStepNumber() + 1);
        return nextStep(item);
    }

    private PlanItem lockPlan(Long examId, Long userId, LocalDate today) {
        requireStudyStage(examAccess.lockMember(examId).getExam(), today);
        PlanItem item = planItemRepository.findForSession(userId, examId, today)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No study plan for today"));
        if (item.isDone()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Session already completed");
        }
        if (item.getStudyDay().getStatus() != StudyDay.Status.PLANNED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Study day is not available");
        }
        return item;
    }

    private void requireStudyStage(Exam exam, LocalDate today) {
        if (exam.getStage() != Exam.Stage.STUDYING || !today.isBefore(exam.getExamDate())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam is not available for study");
        }
    }

    private StudySessionStep currentStep(PlanItem item) {
        if (!item.started() || item.getStudyDay().getStatus() != StudyDay.Status.PLANNED) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Session has not started");
        }
        return findStep(item).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.CONFLICT, "Cards changed. Resume the session"));
    }

    private Optional<StudySessionStep> findStep(PlanItem item) {
        return stepRepository.findNext(item.getId(), item.getExam().getId(), item.getSessionStep());
    }

    private StudySessionDto nextStep(PlanItem item) {
        StudySessionStep next = findStep(item).orElse(null);
        if (next == null) {
            item.setDone(true);
            StudyDay day = item.getStudyDay();
            if (!planItemRepository.existsByStudyDay_IdAndDoneFalseAndIdNot(day.getId(), item.getId())) {
                day.setStatus(StudyDay.Status.DONE);
            }
        } else {
            item.setSessionStep(next.getStepNumber());
        }
        return sessionMapper.toDto(item, next);
    }
}
