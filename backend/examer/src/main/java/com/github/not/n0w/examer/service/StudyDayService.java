package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.model.entity.StudyDay;
import com.github.not.n0w.examer.model.entity.User;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.PlanItemRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
@RequiredArgsConstructor
public class StudyDayService {
    private final UserRepository users;
    private final ExamMemberRepository memberships;
    private final StudyDayRepository studyDays;
    private final PlanItemRepository planItems;
    private final StudyPlanner planner;
    private final ExamAccess access;

    public StudyPlan generatePlan(Long userId) {
        User user = users.findById(userId).orElseThrow();
        var exams = memberships.findByUserIdAndBlockedFalseOrderByExamId(userId);
        return planAt(user, exams, user.now());
    }

    StudyPlan planAt(User user, List<ExamMember> exams, Instant instant) {
        var plan = new StudyPlan(instant.atZone(ZoneId.of(user.getTimezone())), exams);
        orderExams(exams, user.isManualPriorities());
        studyDays.markMissed(user.getId(), plan.today());
        var day = studyDays.findByUser_IdAndDay(user.getId(), plan.today())
                .orElseGet(() -> new StudyDay(user, plan.today()));
        var saved = itemsFor(day);
        boolean closed = day.getStatus() != StudyDay.Status.PLANNED;
        planner.forecast(user.getId(), plan, saved, closed);
        if (!closed) saveToday(day, saved, plan);
        return plan;
    }

    public void refreshExamPlans(Long examId) {
        memberships.findActiveUserIds(examId).forEach(this::generatePlan);
    }

    private void orderExams(List<ExamMember> exams, boolean manual) {
        var byDate = Comparator.comparing((ExamMember m) -> m.getExam().getExamDate())
                .thenComparing(m -> m.getId().examId());
        if (manual) {
            exams.sort(Comparator.comparing(ExamMember::getPriority).thenComparing(byDate));
            return;
        }
        exams.sort(byDate);
        int priority = 1;
        for (var exam : exams) exam.setPriority(priority++);
    }

    private List<PlanItem> itemsFor(StudyDay day) {
        return day.getId() == null ? List.of() : planItems.findAllByStudyDay_Id(day.getId());
    }

    private void saveToday(StudyDay day, List<PlanItem> saved, StudyPlan plan) {
        var today = plan.days().get(plan.today());
        if (today == null) {
            if (day.getId() != null) studyDays.delete(day);
            return;
        }
        if (day.getId() == null) studyDays.save(day);
        Map<Long, PlanItem> existing = new HashMap<>();
        for (var item : saved) existing.put(item.getExam().getId(), item);
        Map<Long, Exam> exams = new HashMap<>();
        for (var membership : plan.exams()) exams.put(membership.getId().examId(), membership.getExam());

        for (var entry : today.getExams()) {
            var item = existing.remove(entry.examId());
            if (entry.started()) continue;
            if (item == null) item = new PlanItem(day, exams.get(entry.examId()));
            item.setReviewCards(entry.reviewCards());
            item.setNewCards(entry.newCards());
            item.setMinutes(entry.minutes());
            if (item.getId() == null) planItems.save(item);
        }
        planItems.deleteAll(existing.values());
        if (today.getExams().stream().allMatch(StudyDayDto.ExamPlan::done)) day.setStatus(StudyDay.Status.DONE);
    }

    public List<StudyDayDto> setDayOff(LocalDate date, boolean dayOff) {
        Long userId = access.currentUserId();
        if (date.isBefore(studyDays.getToday(userId))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot change past days");
        }
        if (memberships.existsByUserIdAndBlockedFalseAndExamExamDate(userId, date)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam day is reserved");
        }
        var day = studyDays.findByUser_IdAndDay(userId, date).orElse(null);
        boolean alreadyOff = day != null && day.getStatus() == StudyDay.Status.DAY_OFF;
        if (alreadyOff != dayOff) {
            if (dayOff) {
                if (day == null) day = new StudyDay(users.findById(userId).orElseThrow(), date);
                reserveDay(day);
            } else {
                studyDays.delete(day);
            }
            studyDays.clearUnstartedFutureDays(userId);
        }
        return getCalendar(YearMonth.from(date));
    }

    private void reserveDay(StudyDay day) {
        var items = itemsFor(day);
        if (day.getStatus() != StudyDay.Status.PLANNED || items.stream().anyMatch(PlanItem::started)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Study day already started");
        }
        planItems.deleteAll(items);
        day.setStatus(StudyDay.Status.DAY_OFF);
        studyDays.save(day);
    }

    public List<StudyDayDto> getCalendar(YearMonth month) {
        Long userId = access.currentUserId();
        var plan = generatePlan(userId);
        var days = plan.days();
        var today = plan.today();
        YearMonth selected = month == null ? YearMonth.from(today) : month;
        LocalDate start = selected.atDay(1);
        LocalDate end = selected.atEndOfMonth();
        for (StudyDay day : studyDays.findByUser_IdAndDayBetween(userId, start, end)) {
            if (day.getDay().isAfter(today) && day.getStatus() == StudyDay.Status.PLANNED) continue;
            days.put(day.getDay(), new StudyDayDto(day.getDay(), day.getStatus()));
        }
        if (!start.isAfter(today)) {
            for (PlanItem item : planItems.getCalendarItems(userId, start, end.isAfter(today) ? today : end)) {
                days.get(item.getStudyDay().getDay()).add(item);
            }
        }
        for (var member : plan.exams()) {
            var exam = member.getExam();
            LocalDate date = exam.getExamDate();
            if (date.isBefore(start) || date.isAfter(end)) continue;
            plan.day(date).getExamEvents()
                    .add(new StudyDayDto.ExamEvent(exam.getId(), exam.getTitle()));
        }
        return List.copyOf(days.subMap(start, true, end, true).values());
    }
}
