package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.User;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface UserRepository extends CrudRepository<User, Long> {
    @Query(value = "select exists (select 1 from pg_timezone_names where name = :timezone)", nativeQuery = true)
    boolean supportsTimezone(String timezone);

    List<User> findByLoginInOrderById(Set<String> logins);

    List<User> findByTimeOffsetMsNotOrderById(long offset);

    void flush();

    Optional<User> findByLogin(String login);

    boolean existsByLoginOrEmailIgnoreCase(String login, String email);
}
