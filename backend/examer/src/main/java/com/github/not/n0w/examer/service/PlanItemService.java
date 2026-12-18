package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.PlanItemDto;
import com.github.not.n0w.examer.model.dto.StudyDayDto;

import java.time.LocalDate;
import java.util.NavigableMap;

public interface PlanItemService {
    int DAILY_MINUTES = 600;

    PlanItemDto generatePlanItem(Long userId, Long examId);
    NavigableMap<LocalDate, StudyDayDto> forecast(Long userId, LocalDate today, LocalDate end);
}
