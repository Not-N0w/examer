package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Exam;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    @Modifying(flushAutomatically = true)
    @Query("delete from Exam e where e.id = :examId")
    void deleteWithMembers(Long examId);

    @Query(value = """
            select e.* from exam e join users u on u.id = e.owner_id
            where e.stage <> 'FINISHED' and now() >= ((e.exam_date + time '22:00') at time zone u.timezone)
            order by e.id for update of e
            """, nativeQuery = true)
    List<Exam> findExpired();

    Optional<Exam> findByInviteCode(String inviteCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Exam> findForUpdateByInviteCode(String inviteCode);
}
