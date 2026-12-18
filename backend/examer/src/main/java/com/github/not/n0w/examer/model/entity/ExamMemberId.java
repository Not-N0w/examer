package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record ExamMemberId(
        @Column(name = "user_id") Long userId,
        @Column(name = "exam_id") Long examId
) implements Serializable {
}
