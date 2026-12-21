package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.ChangeRequestDto;
import com.github.not.n0w.examer.model.dto.ChangeRequestDto.Proposal;
import com.github.not.n0w.examer.service.ChangeRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams/{examId}")
@RequiredArgsConstructor
public class ChangeRequestController {
    private final ChangeRequestService changeRequestService;

    @PostMapping("/cards/{cardId}/change-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public ChangeRequestDto proposeChangeRequest(@PathVariable Long examId,
                                                 @PathVariable Long cardId,
                                                 @Valid @RequestBody Proposal dto) {
        return changeRequestService.proposeChangeRequest(examId, cardId, dto);
    }

    @GetMapping("/change-requests")
    public List<ChangeRequestDto> getPendingChangeRequests(@PathVariable Long examId) {
        return changeRequestService.getPendingChangeRequests(examId);
    }

    @PostMapping("/change-requests/{requestId}/apply")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void applyChangeRequest(@PathVariable Long examId, @PathVariable Long requestId) {
        changeRequestService.review(examId, requestId, true);
    }

    @PostMapping("/change-requests/{requestId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rejectChangeRequest(@PathVariable Long examId, @PathVariable Long requestId) {
        changeRequestService.review(examId, requestId, false);
    }
}
