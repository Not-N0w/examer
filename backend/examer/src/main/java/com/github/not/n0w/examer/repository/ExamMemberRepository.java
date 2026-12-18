package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.ExamMemberId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface ExamMemberRepository extends CrudRepository<ExamMember, ExamMemberId> {
    Optional<ExamMember> findByIdAndBlockedFalse(ExamMemberId id);

    @Query("""
            select m from ExamMember m join fetch m.exam
            where m.id.userId = :userId and m.blocked = false
            order by m.priority, m.exam.examDate, m.id.examId
            """)
    List<ExamMember> findActiveByUser(Long userId);

    @Query("select m.id.userId from ExamMember m where m.id.examId = :examId and not m.blocked order by m.id.userId")
    List<Long> findActiveUserIds(Long examId);

    @Query(value = "select join_exam(:userId, :inviteCode)", nativeQuery = true)
    Long joinExam(Long userId, String inviteCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select m from ExamMember m join fetch m.exam
            where m.id.userId = :userId and m.blocked = false
            order by m.id.examId
            """)
    List<ExamMember> findActiveByUserForUpdate(Long userId);

    @Query("""
            select m from ExamMember m join fetch m.user
            where m.id.examId = :examId and (m.blocked = false or m.exam.owner.id = :viewerId)
            order by m.joinedAt, m.id.userId
            """)
    List<ExamMember> findVisibleMembers(Long examId, Long viewerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from ExamMember m where m.id = :id")
    Optional<ExamMember> findMemberForUpdate(ExamMemberId id);

    @Query("select coalesce(max(m.priority), 0) + 1 from ExamMember m where m.id.userId = :userId")
    int getNextPriority(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from ExamMember m join fetch m.exam where m.id = :id and m.blocked = false")
    Optional<ExamMember> findActiveMemberForUpdate(ExamMemberId id);
}
