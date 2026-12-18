package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.StudyDay;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;

@Data
@AllArgsConstructor
public class StudyDayDto {
    private LocalDate day;
    private StudyDay.Status status;
    private int newCards;
    private int reviewCards;
    private int minutes;

    public void add(PlanItemDto plan) {
        newCards += plan.getNewCards();
        reviewCards += plan.getReviewCards();
        minutes += plan.minutes();
    }
}
