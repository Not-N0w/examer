package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.ChangeRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface ChangeRequestRepository extends CrudRepository<ChangeRequest, Long> {
    @Query("""
            select r from ChangeRequest r where r.card.exam.id = :examId and r.status = :status
            order by r.createdAt, r.id
            """)
    List<ChangeRequest> findByExamAndStatus(Long examId, ChangeRequest.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ChangeRequest> findByIdAndCard_Exam_Id(Long requestId, Long examId);

    @Query(value = "select push_note_as_change_request(:noteId)", nativeQuery = true)
    Long pushNoteAsChangeRequest(Long noteId);

    @Query(value = "select 1 from apply_change_request(:requestId, :moderatorId)", nativeQuery = true)
    void applyChangeRequest(Long requestId, Long moderatorId);

    @Query(value = "select 1 from reject_change_request(:requestId, :moderatorId)", nativeQuery = true)
    void rejectChangeRequest(Long requestId, Long moderatorId);
}
