package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.Optional;

@RepositoryRestResource(exported = false)
public interface ExamMemberRepository extends CrudRepository<ExamMember, ExamMemberId> {
    boolean existsByIdAndBlockedFalse(ExamMemberId id);

    @Query("select coalesce(max(m.priority), 0) + 1 from ExamMember m where m.id.userId = :userId")
    int getNextPriority(@Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from ExamMember m join fetch m.exam where m.id = :id and m.blocked = false")
    Optional<ExamMember> findActiveMemberForUpdate(@Param("id") ExamMemberId id);
}
