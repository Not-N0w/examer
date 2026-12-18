package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.model.dto.PlanItemDto;
import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.model.entity.StudyDay;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.PlanItemRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import com.github.not.n0w.examer.service.PlanItemService;
import com.github.not.n0w.examer.service.StudyDayService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StudyDayServiceImpl implements StudyDayService {
    private final ExamMemberRepository examMemberRepository;
    private final StudyDayRepository studyDayRepository;
    private final PlanItemRepository planItemRepository;
    private final PlanItemService planItemService;
    private final ExamAccess examAccess;

    @Override
    @Transactional
    public List<StudyDayDto> getCalendar(YearMonth month) {
        Long userId = examAccess.currentUserId();
        LocalDate today = generatePlan(userId);
        YearMonth selected = month == null ? YearMonth.from(today) : month;
        LocalDate start = selected.atDay(1);
        LocalDate end = selected.atEndOfMonth();
        var saved = studyDayRepository.getCalendar(userId, start, end);
        if (end.isBefore(today)) {
            return saved;
        }

        var days = planItemService.forecast(userId, today, end);
        saved.forEach(day -> days.put(day.getDay(), day));
        return List.copyOf(days.tailMap(start).values());
    }

    @Override
    @Transactional
    public void setDayOff(LocalDate date, boolean dayOff) {
        Long userId = examAccess.currentUserId();
        LocalDate today = studyDayRepository.getToday(userId);
        if (date.isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot change past days");
        }

        var members = examMemberRepository.findActiveByUserForUpdate(userId);
        StudyDay day = studyDayRepository.findByUser_IdAndDay(userId, date).orElse(null);
        boolean alreadyOff = day != null && day.getStatus() == StudyDay.Status.DAY_OFF;
        if (alreadyOff == dayOff) {
            return;
        }
        if (!dayOff) {
            studyDayRepository.delete(day);
        } else if (day == null) {
            studyDayRepository.insertDayOff(userId, date);
        } else {
            var items = planItemRepository.findAllByStudyDay_Id(day.getId());
            if (day.getStatus() != StudyDay.Status.PLANNED || items.stream().anyMatch(PlanItem::started)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Study day already started");
            }
            planItemRepository.deleteAll(items);
            day.setStatus(StudyDay.Status.DAY_OFF);
        }
        generatePlan(userId, members, today);
    }

    @Override
    @Transactional
    public LocalDate generatePlan(Long userId) {
        LocalDate today = studyDayRepository.getToday(userId);
        generatePlan(userId, examMemberRepository.findActiveByUserForUpdate(userId), today);
        return today;
    }

    private void generatePlan(Long userId, List<ExamMember> members, LocalDate today) {
        studyDayRepository.markMissed(userId, today);
        StudyDay day = studyDayRepository.findByUser_IdAndDay(userId, today).orElseGet(StudyDay::new);
        if (day.getStatus() != StudyDay.Status.PLANNED) {
            return;
        }
        List<PlanItem> items = day.getId() == null ? List.of() : planItemRepository.findAllByStudyDay_Id(day.getId());

        int remaining = PlanItemService.DAILY_MINUTES;
        Map<Long, PlanItem> existing = new HashMap<>();
        for (PlanItem item : items) {
            existing.put(item.getExam().getId(), item);
            if (item.isDone() || (item.started() && item.getExam().canStudyOn(today))) {
                remaining = Math.max(0, remaining - item.getMinutes());
            }
        }

        members.sort(Comparator.comparing(ExamMember::getPriority)
                .thenComparing(m -> m.getExam().getExamDate())
                .thenComparing(m -> m.getId().examId()));
        for (ExamMember member : members) {
            Exam exam = member.getExam();
            if (!exam.canStudyOn(today)) {
                member.setAtRisk(false);
                continue;
            }
            PlanItem item = existing.getOrDefault(exam.getId(), new PlanItem());
            if (item.started()) {
                existing.remove(exam.getId());
                continue;
            }

            PlanItemDto plan = planItemService.generatePlanItem(userId, exam.getId());
            PlanItemDto allocated = plan.limitTo(remaining);
            member.setAtRisk(allocated.cardCount() < plan.cardCount());
            if (allocated.cardCount() == 0) {
                continue;
            }

            item.setReviewCards(allocated.getReviewCards());
            item.setNewCards(allocated.getNewCards());
            item.setMinutes(allocated.minutes());
            if (day.getId() == null) {
                day.setUser(member.getUser());
                day.setDay(today);
                studyDayRepository.save(day);
            }
            if (item.getId() == null) {
                item.setStudyDay(day);
                item.setExam(exam);
                planItemRepository.save(item);
            }
            remaining -= item.getMinutes();
            existing.remove(exam.getId());
        }

        planItemRepository.deleteAll(existing.values().stream().filter(item -> !item.isDone()).toList());
        if (day.getId() != null && !planItemRepository.existsByStudyDay_IdAndDoneFalse(day.getId())) {
            if (items.stream().anyMatch(PlanItem::isDone)) {
                day.setStatus(StudyDay.Status.DONE);
            } else {
                studyDayRepository.delete(day);
            }
        }
    }
}
