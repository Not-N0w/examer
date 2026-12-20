package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.ExamMember;

import java.time.Instant;

public record ExamMemberDto(Long examId, Long userId, String login, String avatarObjectKey,
                            ExamMember.Role role, boolean blocked, Instant joinedAt) {}
