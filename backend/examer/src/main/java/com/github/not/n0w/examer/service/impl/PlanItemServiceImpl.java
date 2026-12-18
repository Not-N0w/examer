package com.github.not.n0w.examer.service.impl;

import com.github.not.n0w.examer.model.dto.PlanItemDto;
import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.model.entity.StudyDay;
import com.github.not.n0w.examer.repository.CardProgressRepository;
import com.github.not.n0w.examer.repository.CardProgressRepository.CalendarStats;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import com.github.not.n0w.examer.service.PlanItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PlanItemServiceImpl implements PlanItemService {
    private final CardProgressRepository cardProgressRepository;
    private final StudyDayRepository studyDayRepository;

    @Override
    public PlanItemDto generatePlanItem(Long userId, Long examId) {
        return cardProgressRepository.getPlanStats(userId, examId)
                .map(cards -> calculate(cards.getNewTotal(), cards.getReviewTotal(), cards.getDueToday(),
                        cards.getStudyDays(), cards.getMinutesPerCard()))
                .orElseGet(() -> new PlanItemDto(0, 0, 0));
    }

    @Override
    public NavigableMap<LocalDate, StudyDayDto> forecast(Long userId, LocalDate today, LocalDate end) {
        var days = new TreeMap<LocalDate, StudyDayDto>();
        var daysOff = new TreeSet<>(studyDayRepository.getDaysOff(userId, today));
        var exams = cardProgressRepository.getCalendarStats(userId, today).stream()
                .collect(Collectors.groupingBy(CalendarStats::getExamId, LinkedHashMap::new, Collectors.toList()));
        for (var cards : exams.values()) {
            forecastExam(cards, end, daysOff, days);
        }
        return days;
    }

    private void forecastExam(List<CalendarStats> cards, LocalDate end,
                              SortedSet<LocalDate> daysOff, Map<LocalDate, StudyDayDto> days) {
        LocalDate start = cards.getFirst().getStartDay();
        LocalDate examDate = cards.getFirst().getExamDate();
        int remaining = Math.toIntExact(ChronoUnit.DAYS.between(start, examDate))
                - daysOff.subSet(start, examDate).size();
        int total = 0;
        long totalMinutes = 0;
        int newCards = 0;
        int due = 0;
        var reviews = new HashMap<LocalDate, Integer>();
        for (var group : cards) {
            total += group.getCards();
            totalMinutes += group.getMinutes();
            if (group.getNextReview() == null) {
                newCards = group.getCards();
            } else if (!group.getNextReview().isAfter(start)) {
                due += group.getCards();
            } else {
                reviews.put(group.getNextReview(), group.getCards());
            }
        }

        int minutes = Math.toIntExact(Math.ceilDiv(totalMinutes, total));
        for (LocalDate day = start; remaining > 0 && total > 0 && !day.isAfter(end); day = day.plusDays(1)) {
            due += reviews.getOrDefault(day, 0);
            if (daysOff.contains(day)) {
                continue;
            }
            var dto = days.getOrDefault(day, new StudyDayDto(day, StudyDay.Status.PLANNED, 0, 0, 0));
            PlanItemDto plan = calculate(newCards, total - newCards, due, remaining, minutes)
                    .limitTo(DAILY_MINUTES - dto.getMinutes());
            remaining--;
            if (plan.cardCount() == 0) {
                continue;
            }

            dto.add(plan);
            days.put(day, dto);
            newCards -= plan.getNewCards();
            due += plan.getNewCards() - plan.getReviewCards();
            total -= plan.getReviewCards();
        }
    }

    private PlanItemDto calculate(int newTotal, int reviewTotal, int dueToday, int days, int minutesPerCard) {
        if (days == 1) {
            return new PlanItemDto(newTotal, dueToday, minutesPerCard);
        }

        int dailyTotal = Math.toIntExact(Math.ceilDiv(2L * newTotal + reviewTotal, days));
        int minimumNew = Math.ceilDiv(newTotal, days - 1);
        int newCards = Math.min(newTotal, Math.max(minimumNew, dailyTotal - dueToday));
        int reviewCards = Math.min(dueToday, dailyTotal - newCards);
        return new PlanItemDto(newCards, reviewCards, minutesPerCard);
    }
}
