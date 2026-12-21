package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.service.StudyDayService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/calendar")
@RequiredArgsConstructor
public class StudyDayController {
    private final StudyDayService calendar;

    @GetMapping
    public List<StudyDayDto> getCalendar(@RequestParam(required = false) YearMonth month) {
        return calendar.getCalendar(month);
    }

    @PutMapping("/{day}/day-off")
    public List<StudyDayDto> setDayOff(@PathVariable LocalDate day) {
        return calendar.setDayOff(day, true);
    }

    @DeleteMapping("/{day}/day-off")
    public List<StudyDayDto> removeDayOff(@PathVariable LocalDate day) {
        return calendar.setDayOff(day, false);
    }
}
