package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@NoArgsConstructor
@Setter
@Entity
@Table(name = "plan_item", uniqueConstraints = @UniqueConstraint(
        name = "plan_item_day_exam_uq", columnNames = {"study_day_id", "exam_id"}))
@DynamicUpdate
public class PlanItem extends BaseEntity {
    public PlanItem(StudyDay day, Exam exam) {
        this.studyDay = day;
        this.exam = exam;
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "study_day_id", nullable = false)
    private StudyDay studyDay;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Column(name = "new_cards", nullable = false)
    private int newCards;

    @Column(name = "review_cards", nullable = false)
    private int reviewCards;

    @Column(nullable = false)
    private int minutes;

    @Column(name = "session_step")
    private Integer sessionStep;

    @Column(name = "is_done", nullable = false)
    private boolean done;

    public boolean started() {
        return done || sessionStep != null;
    }

    public int cardCount() {
        return newCards + reviewCards;
    }
}
