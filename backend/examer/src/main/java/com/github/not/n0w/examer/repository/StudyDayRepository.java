package com.github.not.n0w.examer.repository;

import com.github.not.n0w.examer.model.dto.StudyDayDto;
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
            update study_day d set status = 'MISSED'
            where d.user_id = :userId and d.day < :today and d.status = 'PLANNED'
              and exists (select 1 from plan_item i where i.study_day_id = d.id and not i.is_done)
            """, nativeQuery = true)
    void markMissed(Long userId, LocalDate today);

    @Query("""
            select new com.github.not.n0w.examer.model.dto.StudyDayDto(
                d.day, d.status, cast(coalesce(sum(i.newCards), 0) as integer),
                cast(coalesce(sum(i.reviewCards), 0) as integer), cast(coalesce(sum(i.minutes), 0) as integer))
            from StudyDay d left join PlanItem i on i.studyDay = d
            where d.user.id = :userId and d.day between :start and :end
            group by d.day, d.status order by d.day
            """)
    List<StudyDayDto> getCalendar(Long userId, LocalDate start, LocalDate end);

    @Query(value = "select day from study_day where user_id = :userId and day >= :today and status = 'DAY_OFF'",
            nativeQuery = true)
    List<LocalDate> getDaysOff(Long userId, LocalDate today);

    @Modifying
    @Query(value = """
            insert into study_day (user_id, day, status) values (:userId, :day, 'DAY_OFF')
            on conflict (user_id, day) do nothing
            """, nativeQuery = true)
    void insertDayOff(Long userId, LocalDate day);
}
