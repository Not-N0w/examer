package com.github.not.n0w.examer.controller;

import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.service.StudyDayService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/calendar")
@RequiredArgsConstructor
public class StudyDayController {
    private final StudyDayService studyDayService;

    @GetMapping
    public List<StudyDayDto> getCalendar(@RequestParam(required = false) YearMonth month) {
        return studyDayService.getCalendar(month);
    }

    @PutMapping("/{day}/day-off")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setDayOff(@PathVariable LocalDate day) {
        studyDayService.setDayOff(day, true);
    }

    @DeleteMapping("/{day}/day-off")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDayOff(@PathVariable LocalDate day) {
        studyDayService.setDayOff(day, false);
    }
}
