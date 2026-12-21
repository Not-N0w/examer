package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Exam;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface ExamRepository extends CrudRepository<Exam, Long> {
    void flush();

    @Query(value = """
            select e.* from exam e join users u on u.id = e.owner_id
            where e.stage <> 'FINISHED' and now() >= ((e.exam_date + time '22:00') at time zone u.timezone)
            order by e.id
            """, nativeQuery = true)
    List<Exam> findExpired();

    Optional<Exam> findByInviteCode(String inviteCode);
}
