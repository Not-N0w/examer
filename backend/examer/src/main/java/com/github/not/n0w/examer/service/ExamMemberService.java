package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.ExamMemberDto;

import java.util.List;

public interface ExamMemberService {
    List<ExamMemberDto> getMembers(Long examId);
    void setModerator(Long examId, Long userId, boolean moderator);
    void setBlocked(Long examId, Long userId, boolean blocked);
    void leaveExam(Long examId);
}
