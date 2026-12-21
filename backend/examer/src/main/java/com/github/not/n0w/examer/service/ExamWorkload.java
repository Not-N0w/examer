package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.StudyDayDto.ExamPlan;
import com.github.not.n0w.examer.model.entity.CardProgress;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.repository.CardProgressRepository.StudyCard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

final class ExamWorkload {
    private static final BigDecimal EXPECTED_GRADE = BigDecimal.valueOf(0.5);

    private record Review(LocalDate due, BigDecimal coef, StudyCard card) {}

    private final Exam exam;
    private final ArrayDeque<StudyCard> fresh = new ArrayDeque<>();
    private final PriorityQueue<Review> reviews = new PriorityQueue<>(Comparator.comparing(Review::due)
            .thenComparing(Review::coef).thenComparing(r -> r.card().getId()));
    private long freshMinutes;

    ExamWorkload(Exam exam, List<StudyCard> cards, LocalDate today, boolean inProgress) {
        this.exam = exam;
        for (var card : cards) {
            if (inProgress && card.getInSession()) {
                scheduleReview(card, today, card.getNextReview() == null ? null : card.getCoef());
            } else if (card.getNextReview() != null) {
                reviews.add(new Review(card.getNextReview(), card.getCoef(), card));
            } else if (card.getCoef().signum() == 0) {
                fresh.add(card);
                freshMinutes += card.getMinutes();
            }
        }
    }

    boolean hasWorkBy(LocalDate last) {
        return !fresh.isEmpty() || reviewDue(last);
    }

    ExamPlan planDay(LocalDate day, long daysLeft, int available) {
        int repeated = 0;
        int reviewMinutes = 0;
        while (reviewDue(day) && reviewMinutes + reviews.peek().card().getMinutes() <= available) {
            var review = reviews.remove();
            reviewMinutes += review.card().getMinutes();
            scheduleReview(review.card(), day, review.coef());
            repeated++;
        }

        long target = Math.ceilDiv(freshMinutes, Math.max(1, daysLeft - 1));
        int learned = 0;
        int minutes = 0;
        while (!fresh.isEmpty() && minutes < target) {
            if (minutes + fresh.peek().getMinutes() > available - reviewMinutes) break;
            var card = fresh.remove();
            minutes += card.getMinutes();
            scheduleReview(card, day, null);
            learned++;
        }
        freshMinutes -= minutes;
        return new ExamPlan(exam.getId(), exam.getTitle(), learned, repeated, minutes + reviewMinutes, false, false);
    }

    private boolean reviewDue(LocalDate day) {
        return !reviews.isEmpty() && !reviews.peek().due().isAfter(day);
    }

    private void scheduleReview(StudyCard card, LocalDate day, BigDecimal previous) {
        var coef = previous == null ? EXPECTED_GRADE : CardProgress.average(previous, EXPECTED_GRADE);
        var due = day.plusDays(CardProgress.reviewInterval(coef.doubleValue()));
        reviews.add(new Review(due, coef, card));
    }
}
