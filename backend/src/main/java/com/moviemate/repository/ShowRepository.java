package com.moviemate.repository;

import com.moviemate.entity.Show;
import com.moviemate.entity.enums.ShowStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ShowRepository extends JpaRepository<Show, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Show s JOIN FETCH s.movie JOIN FETCH s.screen sc JOIN FETCH sc.theatre WHERE s.id = :id")
    Optional<Show> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT s FROM Show s JOIN FETCH s.movie JOIN FETCH s.screen sc JOIN FETCH sc.theatre WHERE s.id = :id")
    Optional<Show> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT s FROM Show s
            JOIN FETCH s.movie m
            JOIN FETCH s.screen sc
            JOIN FETCH sc.theatre t
            WHERE s.status = com.moviemate.entity.enums.ShowStatus.ACTIVE
              AND m.id = :movieId
              AND (:city IS NULL OR LOWER(t.city) = LOWER(:city))
              AND (:showDate IS NULL OR s.showDate = :showDate)
              AND (s.showDate > :today OR (s.showDate = :today AND s.startTime >= :nowTime))
            ORDER BY s.showDate ASC, t.name ASC, s.startTime ASC
            """)
    List<Show> findUpcomingShowsForMovie(
            @Param("movieId") Long movieId,
            @Param("city") String city,
            @Param("showDate") LocalDate showDate,
            @Param("today") LocalDate today,
            @Param("nowTime") LocalTime nowTime
    );

    @Query("""
            SELECT DISTINCT s.showDate FROM Show s
            JOIN s.screen sc JOIN sc.theatre t
            WHERE s.status = com.moviemate.entity.enums.ShowStatus.ACTIVE
              AND s.movie.id = :movieId
              AND (:city IS NULL OR LOWER(t.city) = LOWER(:city))
              AND s.showDate >= :today
            ORDER BY s.showDate ASC
            """)
    List<LocalDate> findAvailableDatesForMovie(
            @Param("movieId") Long movieId,
            @Param("city") String city,
            @Param("today") LocalDate today
    );

    @Query("""
            SELECT DISTINCT t.city FROM Show s
            JOIN s.screen sc JOIN sc.theatre t
            WHERE s.status = com.moviemate.entity.enums.ShowStatus.ACTIVE
              AND s.movie.id = :movieId
              AND s.showDate >= :today
            ORDER BY t.city ASC
            """)
    List<String> findAvailableCitiesForMovie(
            @Param("movieId") Long movieId,
            @Param("today") LocalDate today
    );

    @Query("SELECT s FROM Show s JOIN FETCH s.movie JOIN FETCH s.screen sc JOIN FETCH sc.theatre ORDER BY s.showDate DESC, s.startTime ASC")
    List<Show> findAllWithDetails();

    boolean existsByScreenIdAndShowDateAndStartTime(Long screenId, LocalDate showDate, LocalTime startTime);
    long countByStatus(ShowStatus status);
}
