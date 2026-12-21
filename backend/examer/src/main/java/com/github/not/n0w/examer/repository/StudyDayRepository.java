package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.entity.StudyDay;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyDayRepository extends CrudRepository<StudyDay, Long> {
    @Query(value = "select user_today(:userId)", nativeQuery = true)
    LocalDate getToday(Long userId);

    Optional<StudyDay> findByUser_IdAndDay(Long userId, LocalDate day);

    @Modifying
    @Query(value = """
            delete from study_day d where d.user_id = :userId and d.status = 'PLANNED'
              and d.day > user_today(:userId)
              and not exists (select 1 from plan_item i where i.study_day_id = d.id
                              and (i.is_done or i.session_step is not null))
            """, nativeQuery = true)
    void clearUnstartedFutureDays(Long userId);

    @Modifying
    @Query(value = """
            update study_day d set status = 'MISSED'
            where d.user_id = :userId and d.day < :today and d.status = 'PLANNED'
              and exists (select 1 from plan_item i where i.study_day_id = d.id and not i.is_done)
            """, nativeQuery = true)
    void markMissed(Long userId, LocalDate today);

    @Modifying
    @Query(value = """
            update study_day set status = 'PLANNED'
            where user_id = :userId and day >= user_today(:userId) and status = 'MISSED'
            """, nativeQuery = true)
    void reopenAfterReset(Long userId);

    List<StudyDay> findByUser_IdAndDayBetween(Long userId, LocalDate start, LocalDate end);

    @Query(value = """
            select day from study_day where user_id = :userId and day >= :today and status = 'DAY_OFF'
            union
            select e.exam_date from exam_member m join exam e on e.id = m.exam_id
            where m.user_id = :userId and not m.is_blocked and e.exam_date >= :today
            """, nativeQuery = true)
    List<LocalDate> getUnavailableDays(Long userId, LocalDate today);

    @Modifying
    @Query(value = """
            insert into study_day (user_id, day, status) values (:userId, :day, 'DAY_OFF')
            on conflict (user_id, day) do nothing
            """, nativeQuery = true)
    void insertDayOff(Long userId, LocalDate day);
}
