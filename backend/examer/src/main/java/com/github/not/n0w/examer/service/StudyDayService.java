package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.model.entity.StudyDay;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.PlanItemRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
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
import java.util.NavigableMap;

@Service
@RequiredArgsConstructor
public class StudyDayService {
    private final ExamMemberRepository examMemberRepository;
    private final StudyDayRepository studyDayRepository;
    private final PlanItemRepository planItemRepository;
    private final StudyPlanner planner;
    private final ExamAccess examAccess;

    @Transactional
    public List<StudyDayDto> getCalendar(YearMonth month) {
        Long userId = examAccess.currentUserId();
        LocalDate today = studyDayRepository.getToday(userId);
        var days = generatePlan(userId, examMemberRepository.findActiveByUserForUpdate(userId), today);
        YearMonth selected = month == null ? YearMonth.from(today) : month;
        LocalDate start = selected.atDay(1);
        LocalDate end = selected.atEndOfMonth();
        for (StudyDay day : studyDayRepository.findByUser_IdAndDayBetween(userId, start, end)) {
            days.put(day.getDay(), new StudyDayDto(day.getDay(), day.getStatus()));
        }
        for (PlanItem item : planItemRepository.getCalendarItems(userId, start, end)) {
            days.get(item.getStudyDay().getDay()).add(item);
        }
        return List.copyOf(days.subMap(start, true, end, true).values());
    }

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

    @Transactional
    public void refreshExamPlans(Long examId) {
        examMemberRepository.findActiveUserIds(examId).forEach(this::generatePlan);
    }

    @Transactional
    public List<ExamMember> plannedExams(Long userId) {
        var members = examMemberRepository.findActiveByUserForUpdate(userId);
        generatePlan(userId, members, studyDayRepository.getToday(userId));
        return members;
    }

    @Transactional
    public LocalDate generatePlan(Long userId) {
        LocalDate today = studyDayRepository.getToday(userId);
        generatePlan(userId, examMemberRepository.findActiveByUserForUpdate(userId), today);
        return today;
    }

    private NavigableMap<LocalDate, StudyDayDto> generatePlan(Long userId, List<ExamMember> members, LocalDate today) {
        studyDayRepository.markMissed(userId, today);
        StudyDay day = studyDayRepository.findByUser_IdAndDay(userId, today).orElseGet(StudyDay::new);
        boolean closed = day.getStatus() != StudyDay.Status.PLANNED;
        List<PlanItem> items = day.getId() == null ? List.of() : planItemRepository.findAllByStudyDay_Id(day.getId());

        orderExams(members);
        var forecast = planner.forecast(userId, today, members, items, closed);
        if (!closed) {
            saveToday(members, today, day, items, forecast.get(today));
        }
        return forecast;
    }

    private void orderExams(List<ExamMember> members) {
        if (members.isEmpty()) return;
        Comparator<ExamMember> byDate = Comparator.comparing((ExamMember m) -> m.getExam().getExamDate())
                .thenComparing(m -> m.getId().examId());
        if (members.getFirst().getUser().isManualPriorities()) {
            members.sort(Comparator.comparing(ExamMember::getPriority).thenComparing(byDate));
        } else {
            members.sort(byDate);
            for (int i = 0; i < members.size(); i++) {
                members.get(i).setPriority(i + 1);
            }
        }
    }

    private void saveToday(List<ExamMember> members, LocalDate today, StudyDay day, List<PlanItem> items,
                           StudyDayDto plan) {
        if (plan == null) {
            if (day.getId() != null) studyDayRepository.delete(day);
            return;
        }
        if (day.getId() == null) {
            day.setUser(members.getFirst().getUser());
            day.setDay(today);
            studyDayRepository.save(day);
        }

        Map<Long, Exam> exams = new HashMap<>();
        for (var member : members) exams.put(member.getId().examId(), member.getExam());
        Map<Long, PlanItem> existing = new HashMap<>();
        for (var item : items) existing.put(item.getExam().getId(), item);

        for (var entry : plan.getExams()) {
            var item = existing.remove(entry.examId());
            if (entry.started()) continue;
            if (item == null) {
                item = new PlanItem();
                item.setStudyDay(day);
                item.setExam(exams.get(entry.examId()));
            }
            item.setReviewCards(entry.reviewCards());
            item.setNewCards(entry.newCards());
            item.setMinutes(entry.minutes());
            if (item.getId() == null) planItemRepository.save(item);
        }
        planItemRepository.deleteAll(existing.values());
        if (plan.getExams().stream().allMatch(StudyDayDto.ExamPlan::done)) {
            day.setStatus(StudyDay.Status.DONE);
        }
    }
}
