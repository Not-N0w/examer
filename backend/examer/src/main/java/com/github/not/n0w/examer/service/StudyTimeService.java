package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.StudyDayDto;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.User;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.NotificationRepository.Reminder;
import com.github.not.n0w.examer.repository.StudyDayRepository;
import com.github.not.n0w.examer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class StudyTimeService {
    private final UserRepository users;
    private final ExamMemberRepository members;
    private final StudyDayRepository days;
    private final StudyDayService plans;

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public List<Reminder> advance(String title, Set<String> logins, Instant target) {
        var selected = users.findByLoginInOrderById(logins);
        Instant now = Instant.now();
        if (!target.isAfter(now) || target.isAfter(now.plus(Duration.ofHours(48)))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Time must be within the next 48 hours");
        }
        if (selected.size() != logins.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown user");
        }

        var ids = selected.stream().map(User::getId).toList();
        var exams = members.findSharedExams(title, ids, ids.size());
        if (exams.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No shared exam with this title");
        }
        if (exams.size() > 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ambiguous exam title");
        }
        long offset = Duration.between(now, target).toMillis();
        if (selected.stream().anyMatch(user -> offset <= user.getTimeOffsetMs())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Time must move forward for every user");
        }
        var pending = new ArrayList<Reminder>();
        for (User user : selected) {
            var active = members.findByUserIdAndBlockedFalseOrderByExamId(user.getId());
            if (active.stream().noneMatch(m -> m.getId().examId().equals(exams.getFirst()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam membership changed");
            }
            replay(user, active, now.plusMillis(user.getTimeOffsetMs()), target, pending);
            user.setTimeOffsetMs(offset);
        }
        pending.sort(Comparator.comparing(Reminder::at));
        return pending;
    }

    private void replay(User user, List<ExamMember> active, Instant from, Instant target, List<Reminder> pending) {
        var zone = ZoneId.of(user.getTimezone());
        var events = new TreeSet<Instant>();
        events.add(from);
        events.add(target);
        var last = target.atZone(zone).toLocalDate();
        for (var day = from.atZone(zone).toLocalDate(); !day.isAfter(last); day = day.plusDays(1)) {
            events.add(day.atStartOfDay(zone).toInstant());
            events.add(day.atTime(15, 0).atZone(zone).toInstant());
        }
        for (var member : active) {
            events.add(member.getExam().deadline());
        }
        var firstRun = Instant.ofEpochSecond((from.getEpochSecond() / 900 + 1) * 900);
        for (var tick = firstRun; tick.isBefore(target); tick = tick.plusSeconds(900)) {
            var day = tick.atZone(zone).toLocalDate();
            if (active.stream().anyMatch(member -> day.equals(member.lastStudyDay()))) events.add(tick);
        }
        var notified = new HashSet<LocalDate>();
        for (var at : events.subSet(from, true, target, true)) {
            var local = at.atZone(zone);
            var day = local.toLocalDate();
            var plan = plans.generatePlan(user.getId(), active, day, at).get(day);
            if (local.getHour() >= 15 && user.isRemindersEnabled() && user.isEmailVerified()
                    && plan != null && plan.getMinutes() > 0
                    && plan.getExams().stream().noneMatch(StudyDayDto.ExamPlan::started) && notified.add(day)) {
                pending.add(new Reminder(user.getId(), user.getEmail(), at));
            }
        }
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public int reset() {
        var shifted = users.findByTimeOffsetMsNotOrderById(0);
        shifted.forEach(user -> user.setTimeOffsetMs(0));
        users.flush();
        for (var user : shifted) {
            days.reopenAfterReset(user.getId());
            days.clearUnstartedFutureDays(user.getId());
            plans.generatePlan(user.getId());
        }
        return shifted.size();
    }
}
