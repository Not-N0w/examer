package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.model.entity.StudyDay;
import lombok.Getter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
public class StudyDayDto {
    private final LocalDate day;
    private final StudyDay.Status status;
    private int newCards;
    private int reviewCards;
    private int minutes;

    private final List<ExamPlan> exams = new ArrayList<>();
    private final List<ExamEvent> examEvents = new ArrayList<>();

    public record ExamEvent(Long examId, String title) {}

    public StudyDayDto(LocalDate day, StudyDay.Status status) {
        this.day = day;
        this.status = status;
    }

    public StudyDayDto(LocalDate day) {
        this(day, StudyDay.Status.PLANNED);
    }

    public void add(PlanItem item) {
        var exam = item.getExam();
        add(new ExamPlan(exam.getId(), exam.getTitle(), item.getNewCards(), item.getReviewCards(),
                item.getMinutes(), item.started(), item.isDone()));
    }

    public record ExamPlan(Long examId, String title, int newCards, int reviewCards, int minutes,
                           boolean started, boolean done) {}

    public void add(ExamPlan plan) {
        exams.add(plan);
        newCards += plan.newCards();
        reviewCards += plan.reviewCards();
        minutes += plan.minutes();
    }
}
