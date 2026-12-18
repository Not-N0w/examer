package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.ExamMemberDto;
import com.github.not.n0w.examer.service.ExamMemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams/{examId}/members")
@RequiredArgsConstructor
public class ExamMemberController {
    private final ExamMemberService examMemberService;

    @GetMapping
    public List<ExamMemberDto> getMembers(@PathVariable Long examId) {
        return examMemberService.getMembers(examId);
    }

    @PutMapping("/{userId}/moderator")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignModerator(@PathVariable Long examId, @PathVariable Long userId) {
        examMemberService.setModerator(examId, userId, true);
    }

    @DeleteMapping("/{userId}/moderator")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeModerator(@PathVariable Long examId, @PathVariable Long userId) {
        examMemberService.setModerator(examId, userId, false);
    }

    @PutMapping("/{userId}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void blockMember(@PathVariable Long examId, @PathVariable Long userId) {
        examMemberService.setBlocked(examId, userId, true);
    }

    @DeleteMapping("/{userId}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblockMember(@PathVariable Long examId, @PathVariable Long userId) {
        examMemberService.setBlocked(examId, userId, false);
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveExam(@PathVariable Long examId) {
        examMemberService.leaveExam(examId);
    }
}
