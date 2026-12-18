package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.ChangeRequestDto;

import java.util.List;

public interface ChangeRequestService {
    ChangeRequestDto proposeChangeRequest(Long examId, Long cardId, ChangeRequestDto dto);
    List<ChangeRequestDto> getPendingChangeRequests(Long examId);
    void applyChangeRequest(Long examId, Long requestId);
    void rejectChangeRequest(Long examId, Long requestId);
}
