package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.ChangeRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.List;
import java.util.Optional;

@RepositoryRestResource(exported = false)
public interface ChangeRequestRepository extends CrudRepository<ChangeRequest, Long> {
    List<ChangeRequest> findAllByCard_Exam_IdAndStatusOrderByCreatedAtAscIdAsc(Long examId, ChangeRequest.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ChangeRequest> findByIdAndCard_Exam_Id(Long requestId, Long examId);

    @Query(value = "select push_note_as_change_request(:noteId)", nativeQuery = true)
    Long pushNoteAsChangeRequest(@Param("noteId") Long noteId);

    @Query(value = "select 1 from apply_change_request(:requestId, :moderatorId)", nativeQuery = true)
    void applyChangeRequest(@Param("requestId") Long requestId, @Param("moderatorId") Long moderatorId);

    @Query(value = "select 1 from reject_change_request(:requestId, :moderatorId)", nativeQuery = true)
    void rejectChangeRequest(@Param("requestId") Long requestId, @Param("moderatorId") Long moderatorId);
}
