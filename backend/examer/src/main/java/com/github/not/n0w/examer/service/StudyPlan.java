package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

public record StudyPlan(ZonedDateTime now, List<ExamMember> exams, NavigableMap<LocalDate, StudyDayDto> days) {
    private static final int DAILY_MINUTES = 600;

    StudyPlan(ZonedDateTime now, List<ExamMember> exams) {
        this(now, exams, new TreeMap<>());
    }

    LocalDate today() {
        return now.toLocalDate();
    }

    StudyDayDto day(LocalDate date) {
        return days.computeIfAbsent(date, StudyDayDto::new);
    }

    int availableMinutes(LocalDate date, Exam exam, boolean lastDay) {
        var plan = days.get(date);
        int free = DAILY_MINUTES - (plan == null ? 0 : plan.getMinutes());
        if (!lastDay) return free;
        var start = date.equals(today()) ? now.toInstant() : date.atStartOfDay(now.getZone()).toInstant();
        var midnight = date.plusDays(1).atStartOfDay(now.getZone()).toInstant();
        var deadline = exam.deadline();
        var end = deadline.isBefore(midnight) ? deadline : midnight;
        long remaining = Duration.between(start, end).toMinutes();
        if (remaining >= DAILY_MINUTES) return free;
        int pending = plan == null ? 0 : plan.getExams().stream().filter(e -> !e.done())
                .mapToInt(StudyDayDto.ExamPlan::minutes).sum();
        return Math.min(free, (int) remaining - pending);
    }
}
