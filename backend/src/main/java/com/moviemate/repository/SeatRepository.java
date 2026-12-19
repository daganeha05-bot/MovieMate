package com.moviemate.repository;

import com.moviemate.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByScreenIdOrderByRowLabelAscSeatNumberAsc(Long screenId);
    List<Seat> findByIdInAndScreenId(Collection<Long> ids, Long screenId);
    long countByScreenId(Long screenId);
}
