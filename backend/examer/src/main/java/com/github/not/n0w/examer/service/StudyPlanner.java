package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.model.entity.CardProgress;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.CardProgressRepository.StudyCard;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.NavigableMap;
import java.util.PriorityQueue;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

@Service
@RequiredArgsConstructor
public class StudyPlanner {
    private static final int DAILY_MINUTES = 600;

    private final CardProgressRepository progress;
    private final StudyDayRepository studyDays;

    private record Review(LocalDate due, StudyCard card) {}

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

    NavigableMap<LocalDate, StudyDayDto> forecast(Long userId, LocalDate today, List<ExamMember> members,
                                                List<PlanItem> saved, boolean todayClosed, Instant now) {
        var days = new TreeMap<LocalDate, StudyDayDto>();
        var daysOff = new TreeSet<>(studyDays.getUnavailableDays(userId, today));
        boolean unavailableToday = daysOff.contains(today);
        if (todayClosed) daysOff.add(today);

        var started = new HashSet<Long>();
        for (var item : saved) {
            if (!item.started() || (unavailableToday && !item.isDone())) continue;
            started.add(item.getExam().getId());
            if (item.isDone() || item.getExam().canStudyAt(now)) {
                days.computeIfAbsent(today, StudyDayDto::new).add(item);
            }
        }

        for (var member : members) {
            var exam = member.getExam();
            if (!exam.canStudyAt(now) || today.isAfter(member.lastStudyDay())) {
                member.setAtRisk(false);
                continue;
            }
            var start = started.contains(exam.getId()) ? today.plusDays(1) : today;
            var cards = progress.getStudyCards(userId, exam.getId(), today);
            var queue = new StudyQueue(cards, today, unavailableToday);
            LocalDate last = member.lastStudyDay();
            while (!last.isBefore(today) && daysOff.contains(last)) last = last.minusDays(1);
            allocate(member, start, last, today, daysOff, days, queue, now);
            member.setAtRisk(queue.hasWorkBy(last));
        }
        return days;
    }

    private void allocate(ExamMember member, LocalDate start, LocalDate last, LocalDate today,
                          SortedSet<LocalDate> daysOff, NavigableMap<LocalDate, StudyDayDto> days, StudyQueue queue, Instant now) {
        var exam = member.getExam();
        if (start.isAfter(last)) return;
        long remaining = ChronoUnit.DAYS.between(start, last) + 1 - daysOff.subSet(start, last.plusDays(1)).size();
        for (LocalDate day = start; remaining > 0 && queue.hasWorkBy(last); day = day.plusDays(1)) {
            if (daysOff.contains(day)) continue;
            var planned = days.get(day);
            int available = DAILY_MINUTES - (planned == null ? 0 : planned.getMinutes());
            if (day.equals(last)) {
                var zone = ZoneId.of(member.getUser().getTimezone());
                var from = day.equals(today) ? now : day.atStartOfDay(zone).toInstant();
                var midnight = day.plusDays(1).atStartOfDay(zone).toInstant();
                var until = exam.deadline().isBefore(midnight) ? exam.deadline() : midnight;
                long minutes = Duration.between(from, until).toMinutes();
                int pending = planned == null ? 0 : planned.getExams().stream()
                        .filter(e -> !e.done()).mapToInt(StudyDayDto.ExamPlan::minutes).sum();
                available = Math.min(available, (int) minutes - pending);
            }
            var entry = queue.planDay(exam, day, remaining, available);
            if (entry.minutes() > 0) days.computeIfAbsent(day, StudyDayDto::new).add(entry);
            remaining--;
        }
    }

    private static class StudyQueue {
        private final ArrayDeque<StudyCard> fresh = new ArrayDeque<>();
        private final PriorityQueue<Review> reviews = new PriorityQueue<>(Comparator.comparing(Review::due)
                .thenComparingDouble(r -> r.card().getCoef()).thenComparingLong(r -> r.card().getId()));

        StudyQueue(List<StudyCard> cards, LocalDate today, boolean unavailableToday) {
            for (var card : cards) {
                if (!unavailableToday && card.getInSession()) scheduleReview(card, today);
                else if (card.getNextReview() != null) reviews.add(new Review(card.getNextReview(), card));
                else if (card.getCoef() == 0) fresh.add(card);
            }
        }

        boolean hasWorkBy(LocalDate last) {
            return !fresh.isEmpty() || reviewDue(last);
        }

        private boolean reviewDue(LocalDate day) {
            return !reviews.isEmpty() && !reviews.peek().due().isAfter(day);
        }

        private void scheduleReview(StudyCard card, LocalDate day) {
            reviews.add(new Review(day.plusDays(CardProgress.reviewInterval(card.getCoef())), card));
        }

        StudyDayDto.ExamPlan planDay(Exam exam, LocalDate day, long remaining, int available) {
            long target = Math.ceilDiv(fresh.size(), Math.max(1L, remaining - 1));
            int learned = 0;
            int repeated = 0;
            int minutes = 0;
            while (learned < target && minutes + fresh.peek().getMinutes() <= available) {
                var card = fresh.remove();
                minutes += card.getMinutes();
                scheduleReview(card, day);
                learned++;
            }
            while (reviewDue(day) && minutes + reviews.peek().card().getMinutes() <= available) {
                var card = reviews.remove().card();
                minutes += card.getMinutes();
                scheduleReview(card, day);
                repeated++;
            }
            return new StudyDayDto.ExamPlan(exam.getId(), exam.getTitle(), learned, repeated, minutes, false, false);
        }
    }
}
