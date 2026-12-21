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

    private final ExamService exams;

    @GetMapping
    public List<ExamDto> getExams() {
        return exams.getExams();
    }

    @GetMapping("/stats")
    public List<ExamStatsDto> getExamStats(@RequestParam(required = false) Long examId) {
        return exams.getExamStats(examId);
    }

    @GetMapping("/{examId}")
    public ExamDto getExam(@PathVariable Long examId) {
        return exams.getExam(examId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamDto createExam(@Valid @RequestBody ExamInput request) {
        return exams.createExam(request);
    }

    @PatchMapping("/{examId}")
    public ExamDto updateExam(@PathVariable Long examId, @Valid @RequestBody ExamInput request) {
        return exams.updateExam(examId, request);
    }

    @DeleteMapping("/{examId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExam(@PathVariable Long examId) {
        exams.deleteExam(examId);
    }

    @PostMapping("/{examId}/next-stage")
    public ExamDto nextStage(@PathVariable Long examId) {
        return exams.nextStage(examId);
    }

    @GetMapping("/{examId}/invite")
    public ExamInviteDto getInvite(@PathVariable Long examId) {
        String code = exams.getExam(examId).inviteCode();
        String url = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/exams/join/{inviteCode}")
                .buildAndExpand(code)
                .toUriString();
        return new ExamInviteDto(code, url);
    }

    @GetMapping(JOIN_PATH)
    public ExamPreviewDto previewInvite(@PathVariable String inviteCode) {
        return exams.previewInvite(inviteCode);
    }

    @PostMapping(JOIN_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    public ExamDto joinExam(@PathVariable String inviteCode) {
        return exams.joinExam(inviteCode);
    }

    @PatchMapping("/priority")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePriorities(@RequestBody @NotEmpty List<@NotNull @Valid ExamPriorityDto> priorities) {
        exams.updatePriorities(priorities);
    }

    @DeleteMapping("/priority")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPriorities() {
        exams.resetPriorities();
    }
}
