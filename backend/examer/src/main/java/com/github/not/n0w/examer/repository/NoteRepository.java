package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Note;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends CrudRepository<Note, Long> {
    List<Note> findByCardIdAndUserIdOrderByCreatedAtDescIdDesc(Long cardId, Long userId);

    Optional<Note> findByIdAndCardIdAndUserId(Long id, Long cardId, Long userId);
}
