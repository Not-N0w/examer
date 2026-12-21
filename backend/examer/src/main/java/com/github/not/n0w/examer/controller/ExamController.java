package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.model.dto.ExamDto.ExamInput;
import com.github.not.n0w.examer.model.dto.ExamInviteDto;
import com.github.not.n0w.examer.model.dto.ExamPreviewDto;
import com.github.not.n0w.examer.model.dto.ExamPriorityDto;
import com.github.not.n0w.examer.model.dto.ExamStatsDto;
import com.github.not.n0w.examer.service.ExamService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
public class ExamController {
    private static final String JOIN_PATH = "/join/{inviteCode:[0-9a-f]{32}}";

    private final ExamService examService;

    @GetMapping
    public List<ExamDto> getExams() {
        return examService.getExams();
    }

    @GetMapping("/stats")
    public List<ExamStatsDto> getExamStats(@RequestParam(required = false) Long examId) {
        return examService.getExamStats(examId);
    }

    @GetMapping("/{examId}")
    public ExamDto getExam(@PathVariable Long examId) {
        return examService.getExam(examId);
    }

    @GetMapping("/{examId}/invite")
    public ExamInviteDto getInvite(@PathVariable Long examId) {
        String code = examService.getExam(examId).inviteCode();
        String url = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/exams/join/{inviteCode}")
                .buildAndExpand(code)
                .toUriString();
        return new ExamInviteDto(code, url);
    }

    @GetMapping(JOIN_PATH)
    public ExamPreviewDto previewInvite(@PathVariable String inviteCode) {
        return examService.previewInvite(inviteCode);
    }

    @PostMapping(JOIN_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    public ExamDto joinExam(@PathVariable String inviteCode) {
        return examService.joinExam(inviteCode);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamDto createExam(@Valid @RequestBody ExamInput dto) {
        return examService.createExam(dto);
    }

    @PatchMapping("/{examId}")
    public ExamDto updateExam(@PathVariable Long examId, @Valid @RequestBody ExamInput dto) {
        return examService.updateExam(examId, dto);
    }

    @DeleteMapping("/{examId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExam(@PathVariable Long examId) {
        examService.deleteExam(examId);
    }

    @DeleteMapping("/priority")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPriorities() {
        examService.resetPriorities();
    }

    @PatchMapping("/priority")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePriorities(@RequestBody @NotEmpty List<@NotNull @Valid ExamPriorityDto> priorities) {
        examService.updatePriorities(priorities);
    }

    @PostMapping("/{examId}/next-stage")
    public ExamDto nextStage(@PathVariable Long examId) {
        return examService.nextStage(examId);
    }
}
