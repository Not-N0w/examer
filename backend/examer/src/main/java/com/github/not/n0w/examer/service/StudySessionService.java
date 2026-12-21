package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.mapper.CardMapper;
import com.github.not.n0w.examer.model.dto.CardAnswerDto.Grade;
import com.github.not.n0w.examer.model.dto.StudySessionDto;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.model.entity.StudyDay;
import com.github.not.n0w.examer.model.entity.StudySessionStep;
import com.github.not.n0w.examer.repository.PlanItemRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import com.github.not.n0w.examer.repository.StudySessionStepRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
@RequiredArgsConstructor
public class StudySessionService {
    private final ExamAccess examAccess;
    private final StudyDayRepository studyDayRepository;
    private final PlanItemRepository planItemRepository;
    private final StudySessionStepRepository stepRepository;
    private final StudyDayService studyDayService;
    private final CardAnswerService cardAnswerService;
    private final CardMapper cardMapper;

    public StudySessionDto startSession(Long examId) {
        Long userId = examAccess.currentUserId();
        LocalDate today = studyDayService.generatePlan(userId);
        PlanItem item = requirePlan(examAccess.requireStudent(examId), today);
        generateSession(item);
        return nextStep(item);
    }

    private void generateSession(PlanItem item) {
        if (item.getSessionStep() != null) {
            return;
        }

        int cards = stepRepository.generateSteps(item.getId(), item.getReviewCards(), item.getNewCards()) / 2;
        if (cards == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No cards to study today");
        }

        int planned = item.cardCount();
        if (cards < planned) {
            int reviews = stepRepository.countByPlanItem_IdAndPhase(item.getId(), StudySessionStep.Phase.REVIEW);
            item.setReviewCards(reviews);
            item.setNewCards(cards - reviews);
            item.setMinutes(item.getMinutes() * cards / planned);
        }
        item.setSessionStep(1);
    }

    @Transactional(readOnly = true)
    public StudySessionDto getSession(Long examId) {
        var member = examAccess.requireMember(examId);
        Long userId = member.getId().userId();
        LocalDate today = studyDayRepository.getToday(userId);
        PlanItem item = planItemRepository.findByStudyDayUserIdAndExamIdAndStudyDayDay(userId, examId, today)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No session for today"));
        examAccess.requireStudyStage(member);
        return toDto(item, item.isDone() ? null : currentStep(item));
    }

    public StudySessionDto advance(Long examId, Long stepId, Grade answer) {
        var member = examAccess.requireStudent(examId);
        PlanItem item = requirePlan(member, studyDayRepository.getToday(member.getId().userId()));
        StudySessionStep step = currentStep(item);
        if (!step.getId().equals(stepId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unexpected session step");
        }
        boolean requiresGrade = step.getPhase() != StudySessionStep.Phase.LEARN;
        if (requiresGrade != (answer != null)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid action for this phase");
        }
        if (answer != null) {
            cardAnswerService.recordAnswer(member, step.getCard().getId(), answer);
        }
        item.setSessionStep((requiresGrade ? step.getStepNumber() : item.cardCount()) + 1);
        return nextStep(item);
    }

    private StudySessionDto toDto(PlanItem item, StudySessionStep step) {
        var phase = step == null ? null : step.getPhase();
        boolean learning = phase == StudySessionStep.Phase.LEARN;
        int grouped = Math.max(0, item.getNewCards() - 1);
        int offset = phase == StudySessionStep.Phase.MIXED ? grouped : 0;
        return new StudySessionDto(item.getId(), item.getExam().getId(), item.getStudyDay().getDay(),
                item.getReviewCards(), item.getNewCards(), 2 * item.cardCount() - grouped,
                step == null ? null : step.getId(), step == null ? null : step.getStepNumber() - offset,
                phase, step == null || learning ? null : cardMapper.toDto(step.getCard()),
                learning ? cardMapper.toDtos(stepRepository.findLearningCards(item.getId(), step.getStepNumber()))
                        : List.of(), item.isDone());
    }

    private PlanItem requirePlan(ExamMember member, LocalDate today) {
        var id = member.getId();
        PlanItem item = planItemRepository.findByStudyDayUserIdAndExamIdAndStudyDayDay(id.userId(), id.examId(), today)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No study plan for today"));
        if (item.isDone()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Session already completed");
        }
        if (item.getStudyDay().getStatus() != StudyDay.Status.PLANNED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Study day is not available");
        }
        return item;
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
            if (!planItemRepository.existsByStudyDay_IdAndDoneFalse(day.getId())) {
                day.setStatus(StudyDay.Status.DONE);
            }
        } else {
            item.setSessionStep(next.getStepNumber());
        }
        return toDto(item, next);
    }
}
