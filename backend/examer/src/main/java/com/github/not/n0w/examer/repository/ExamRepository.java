package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Exam;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface ExamRepository extends CrudRepository<Exam, Long> {
    Optional<Exam> findByInviteCode(String inviteCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Exam> findForUpdateByInviteCode(String inviteCode);
}
