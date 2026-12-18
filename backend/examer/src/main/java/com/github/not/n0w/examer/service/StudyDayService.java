package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.StudyDayDto;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface StudyDayService {
    LocalDate generatePlan(Long userId);
    List<StudyDayDto> getCalendar(YearMonth month);
    void setDayOff(LocalDate day, boolean dayOff);
}
