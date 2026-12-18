package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.ChangeRequestDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public interface ChangeRequestService {
    ChangeRequestDto proposeChangeRequest(@NotNull Long examId, @NotNull Long cardId, @NotNull @Valid ChangeRequestDto dto);
    List<ChangeRequestDto> getPendingChangeRequests(@NotNull Long examId);
    void applyChangeRequest(@NotNull Long examId, @NotNull Long requestId);
    void rejectChangeRequest(@NotNull Long examId, @NotNull Long requestId);
}
