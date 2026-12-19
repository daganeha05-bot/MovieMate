package com.moviemate.repository;

import com.moviemate.entity.Screen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface ScreenRepository extends JpaRepository<Screen, Long> {
    List<Screen> findByTheatreIdOrderByNameAsc(Long theatreId);
    Optional<Screen> findByTheatreIdAndNameIgnoreCase(Long theatreId, String name);

    @Query("SELECT s FROM Screen s JOIN FETCH s.theatre ORDER BY s.theatre.city, s.theatre.name, s.name")
    List<Screen> findAllWithTheatre();
}
