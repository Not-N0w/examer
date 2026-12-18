package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.service.ExamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
public class ExamController {
    private final ExamService examService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamDto createExam(@Valid @RequestBody ExamDto dto) {
        return examService.createExam(dto);
    }

    @PostMapping("/{examId}/next-stage")
    public ExamDto nextStage(@PathVariable("examId") Long examId) {
        return examService.nextStage(examId);
    }
}
