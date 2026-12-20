package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.Note;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends CrudRepository<Note, Long> {
    @Query("""
            select n from Note n where n.card.id = :cardId and n.user.id = :userId
            order by n.createdAt desc, n.id desc
            """)
    List<Note> findNotes(Long cardId, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Note> findByIdAndCard_IdAndUser_Id(Long id, Long cardId, Long userId);
}
