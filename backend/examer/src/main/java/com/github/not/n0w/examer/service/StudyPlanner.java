package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

@Service
@RequiredArgsConstructor
public class StudyPlanner {
    private final CardProgressRepository progress;
    private final StudyDayRepository studyDays;

    UnaryOperator<LocalDate> reviewDates(ExamMember member) {
        if (member.effectiveStage() != Exam.Stage.STUDYING) return date -> null;
        var userId = member.getId().userId();
        var today = studyDays.getToday(userId);
        var unavailable = new HashSet<>(studyDays.getUnavailableDays(userId, today));
        var last = member.lastStudyDay();
        return date -> {
            if (date == null) return null;
            if (date.isBefore(today)) date = today;
            while (unavailable.contains(date)) date = date.plusDays(1);
            return date.isAfter(last) ? null : date;
        };
    }

    void forecast(Long userId, StudyPlan plan, List<PlanItem> saved, boolean closed) {
        var today = plan.today();
        var unavailable = new TreeSet<>(studyDays.getUnavailableDays(userId, today));
        var started = new HashSet<Long>();
        for (var item : saved) {
            if (!item.started()) continue;
            boolean canContinue = !unavailable.contains(today) && item.getExam().canStudyAt(plan.now().toInstant());
            if (!item.isDone() && !canContinue) continue;
            started.add(item.getExam().getId());
            plan.day(today).add(item);
        }
        if (closed) unavailable.add(today);
        for (var membership : plan.exams()) {
            boolean inProgress = started.contains(membership.getExam().getId());
            scheduleExam(plan, membership, unavailable, inProgress);
        }
    }

    private void scheduleExam(StudyPlan plan, ExamMember membership, SortedSet<LocalDate> unavailable, boolean started) {
        Exam exam = membership.getExam();
        LocalDate today = plan.today();
        LocalDate last = membership.lastStudyDay();
        membership.setAtRisk(false);
        if (!exam.canStudyAt(plan.now().toInstant()) || last.isBefore(today)) return;

        var cards = progress.getStudyCards(membership.getId().userId(), exam.getId(), today);
        var work = new ExamWorkload(exam, cards, today, started);
        LocalDate start = started ? today.plusDays(1) : today;
        while (!last.isBefore(start) && unavailable.contains(last)) last = last.minusDays(1);
        if (last.isBefore(start)) {
            membership.setAtRisk(work.hasWorkBy(membership.lastStudyDay()));
            return;
        }

        LocalDate end = last.plusDays(1);
        long daysLeft = ChronoUnit.DAYS.between(start, end) - unavailable.subSet(start, end).size();
        for (var day = start; daysLeft > 0 && work.hasWorkBy(last); day = day.plusDays(1)) {
            if (unavailable.contains(day)) continue;
            int available = plan.availableMinutes(day, exam, daysLeft == 1);
            var entry = work.planDay(day, daysLeft, available);
            if (entry.minutes() > 0) plan.day(day).add(entry);
            daysLeft--;
        }
        membership.setAtRisk(work.hasWorkBy(last));
    }
}
