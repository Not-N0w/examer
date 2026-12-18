package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@Entity
@Table(name = "plan_item", uniqueConstraints = @UniqueConstraint(
        name = "plan_item_day_exam_uq", columnNames = {"study_day_id", "exam_id"}))
@DynamicUpdate
public class PlanItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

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

    @Column(name = "is_done", nullable = false)
    private boolean done;
}
