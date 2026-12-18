package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.PlanItem;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PlanItemRepository extends CrudRepository<PlanItem, Long> {
    List<PlanItem> findAllByStudyDay_Id(Long studyDayId);

    boolean existsByStudyDay_User_IdAndStudyDay_DayAndExam_Id(Long userId, LocalDate day, Long examId);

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

    boolean existsByStudyDay_IdAndDoneFalseAndIdNot(Long studyDayId, Long id);

    @Modifying
    @Query(value = """
            delete from plan_item p using study_day d
            where p.study_day_id = d.id and p.exam_id = :examId and d.user_id = :userId
              and d.day >= user_today(:userId) and not p.is_done
            """, nativeQuery = true)
    void deleteUpcomingForMember(Long examId, Long userId);
}
