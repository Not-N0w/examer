package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.ExamMember;
import lombok.Data;

import java.time.Instant;

@Data
public class ExamMemberDto {
    private Long examId;
    private Long userId;
    private String login;
    private String avatarObjectKey;
    private ExamMember.Role role;
    private boolean blocked;
    private Instant joinedAt;
}
