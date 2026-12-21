package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.repository.ExamMemberRepository;
import com.github.not.n0w.examer.repository.ExamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class StudyScheduler {
    private final ExamRepository exams;
    private final ExamMemberRepository members;
    private final StudyDayService studyDays;

    @Scheduled(cron = "0 * * * * *")
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void finishExams() {
        for (Exam exam : exams.findExpired()) {
            exam.setStage(Exam.Stage.FINISHED);
            studyDays.refreshExamPlans(exam.getId());
        }
    }

    @Scheduled(cron = "0 */15 * * * *", zone = "UTC")
    public void refreshPlans() {
        members.findStudyingUserIds().forEach(studyDays::generatePlan);
    }
}
