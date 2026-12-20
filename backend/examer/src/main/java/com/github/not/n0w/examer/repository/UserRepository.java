package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    @Query(value = "select exists (select 1 from pg_timezone_names where name = :timezone)", nativeQuery = true)
    boolean supportsTimezone(String timezone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockById(Long id);

    Optional<User> findByLogin(String login);

    boolean existsByLoginOrEmailIgnoreCase(String login, String email);
}
