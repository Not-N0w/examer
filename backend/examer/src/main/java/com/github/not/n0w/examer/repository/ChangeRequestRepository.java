package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.ChangeRequest;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface ChangeRequestRepository extends CrudRepository<ChangeRequest, Long> {
    List<ChangeRequest> findByCardExamIdAndStatusOrderByCreatedAtAscIdAsc(Long examId, ChangeRequest.Status status);

    Optional<ChangeRequest> findByIdAndCardExamId(Long requestId, Long examId);

    @Query(value = "select push_note_as_change_request(:noteId)", nativeQuery = true)
    Long pushNoteAsChangeRequest(Long noteId);

    @Query(value = "select 1 from review_change_request(:requestId, :moderatorId, :accept)", nativeQuery = true)
    void review(Long requestId, Long moderatorId, boolean accept);
}
