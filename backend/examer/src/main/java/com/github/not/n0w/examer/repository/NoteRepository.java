package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Note;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.List;
import java.util.Optional;

@RepositoryRestResource(exported = false)
public interface NoteRepository extends CrudRepository<Note, Long> {
    List<Note> findAllByCard_IdAndUser_IdOrderByCreatedAtDescIdDesc(Long cardId, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Note> findByIdAndCard_IdAndUser_Id(Long id, Long cardId, Long userId);
}
