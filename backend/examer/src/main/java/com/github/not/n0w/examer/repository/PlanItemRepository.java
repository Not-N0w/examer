package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.PlanItem;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PlanItemRepository extends CrudRepository<PlanItem, Long> {
    @Query("""
            select i from PlanItem i join fetch i.studyDay d join fetch i.exam e
            join ExamMember m on m.exam = e and m.user = d.user
            where d.user.id = :userId and d.day between :start and :end and not m.blocked
            order by m.priority, e.examDate, e.id
            """)
    List<PlanItem> getCalendarItems(Long userId, LocalDate start, LocalDate end);

    List<PlanItem> findAllByStudyDay_Id(Long studyDayId);

    @Query(value = """
            select i.* from plan_item i join study_day d on d.id = i.study_day_id
            where d.user_id = :userId and d.day = :day and i.exam_id = :examId
            for update of d, i
            """, nativeQuery = true)
    Optional<PlanItem> findForSession(Long userId, Long examId, LocalDate day);

    @Query("""
            select i from PlanItem i join fetch i.studyDay d join fetch i.exam
            where d.user.id = :userId and d.day = :day and i.exam.id = :examId
            """)
    Optional<PlanItem> findSession(Long userId, Long examId, LocalDate day);

    boolean existsByStudyDay_IdAndDoneFalse(Long studyDayId);

    @Modifying
    @Query(value = """
            delete from plan_item p using study_day d
            where p.study_day_id = d.id and p.exam_id = :examId and d.user_id = :userId
              and d.day >= user_today(:userId) and not p.is_done
            """, nativeQuery = true)
    void deleteUpcomingForMember(Long examId, Long userId);
}
