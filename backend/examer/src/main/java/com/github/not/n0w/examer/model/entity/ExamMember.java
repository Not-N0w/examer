package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Generated;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Data
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "exam_member")
@DynamicUpdate
public class ExamMember {

    @EqualsAndHashCode.Include
    @ToString.Include
    @EmbeddedId
    @Setter(AccessLevel.NONE)
    private ExamMemberId id;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @MapsId("examId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.MEMBER;

    @Column(nullable = false)
    private Integer priority;

    @Column(name = "is_blocked", nullable = false)
    private boolean blocked;

    @Column(name = "is_at_risk", nullable = false)
    private boolean atRisk;

    @Generated
    @Column(name = "joined_at", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Instant joinedAt;

    public LocalDate lastStudyDay() {
        LocalDate last = exam.getExamDate().minusDays(1);
        LocalDate cutoff = exam.deadline().minusNanos(1).atZone(ZoneId.of(user.getTimezone())).toLocalDate();
        return last.isBefore(cutoff) ? last : cutoff;
    }

    public LocalDate visibleReviewDate(LocalDate date) {
        return date != null && exam.canStudyNow() && !date.isAfter(lastStudyDay()) ? date : null;
    }

    public boolean isOwner() {
        return role == Role.OWNER && exam.getOwner().getId().equals(id.userId());
    }

    public boolean canModerate() {
        return role == Role.OWNER || role == Role.MODERATOR;
    }

    public enum Role {
        OWNER, MODERATOR, MEMBER
    }
}
