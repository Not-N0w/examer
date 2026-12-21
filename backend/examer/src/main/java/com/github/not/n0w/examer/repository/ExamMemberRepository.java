package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.dto.ExamStatsDto;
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

    @Query(value = """
            select exists (select 1 from exam_member m join exam e on e.id = m.exam_id
                           where m.user_id = :userId and not m.is_blocked and e.exam_date = user_today(:userId))
            """, nativeQuery = true)
    boolean hasExamToday(Long userId);

    @Query("""
            select new com.github.not.n0w.examer.model.dto.ExamStatsDto(
                e.id, e.title, e.examDate, e.stage, count(c.id), count(p.id.cardId),
                count(c.id) - count(p.id.cardId),
                cast(coalesce(round(100.0 * count(p.id.cardId) / nullif(count(c.id), 0)), 0) as integer),
                cast(round(100 * avg(coalesce(p.coef, 0))) as integer), m.atRisk)
            from ExamMember m join m.exam e
            left join Card c on c.exam = e and length(trim(c.answer)) > 0
            left join CardProgress p on p.card = c and p.user = m.user
                and (p.coef > 0 or p.nextReview is not null)
            where m.id.userId = :userId and not m.blocked
              and (:examId is null or e.id = :examId)
            group by e.id, e.title, e.examDate, e.stage, m.priority, m.atRisk
            order by m.priority, e.examDate, e.id
            """)
    List<ExamStatsDto> getExamStats(Long userId, Long examId);

    @Query("""
            select distinct m.id.userId from ExamMember m
            where m.exam.owner.id = :ownerId and m.exam.stage = STUDYING and not m.blocked
            order by m.id.userId
            """)
    List<Long> findStudentsOfOwner(Long ownerId);

    @Query("select distinct m.id.userId from ExamMember m where not m.blocked and m.exam.stage = STUDYING")
    List<Long> findStudyingUserIds();

    @Query("select m.id.userId from ExamMember m where m.id.examId = :examId and not m.blocked order by m.id.userId")
    List<Long> findActiveUserIds(Long examId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select m from ExamMember m
            where m.id.examId = :examId and not m.blocked and m.id.userId <> :ownerId
            order by case when m.role = MODERATOR then 0 else 1 end, m.joinedAt, m.id.userId
            limit 1
            """)
    Optional<ExamMember> findSuccessor(Long examId, Long ownerId);

    @Query("""
            select m.id.examId from ExamMember m
            where m.exam.title = :title and not m.blocked and m.id.userId in :ids
            group by m.id.examId having count(m) = :size
            """)
    List<Long> findSharedExams(String title, List<Long> ids, long size);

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
