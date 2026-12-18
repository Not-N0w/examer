package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.model.dto.ExamPreviewDto;
import com.github.not.n0w.examer.model.dto.ExamPriorityDto;

import java.util.List;

public interface ExamService {
    List<ExamDto> getExams();
    ExamDto getExam(Long examId);
    ExamPreviewDto previewInvite(String inviteCode);
    ExamDto joinExam(String inviteCode);
    ExamDto createExam(ExamDto dto);
    void updatePriorities(List<ExamPriorityDto> priorities);
    ExamDto nextStage(Long examId);
}
