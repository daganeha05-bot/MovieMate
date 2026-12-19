package com.moviemate.repository;

import com.moviemate.entity.BookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {

    @Query("SELECT bs.seat.id FROM BookingSeat bs WHERE bs.show.id = :showId AND bs.activeLock = 1")
    Set<Long> findBookedSeatIdsByShowId(@Param("showId") Long showId);

    @Query("SELECT bs.seat.seatCode FROM BookingSeat bs WHERE bs.show.id = :showId AND bs.seat.id IN :seatIds AND bs.activeLock = 1")
    List<String> findConflictingSeatCodes(@Param("showId") Long showId, @Param("seatIds") Collection<Long> seatIds);

    @Query("SELECT COUNT(bs) FROM BookingSeat bs WHERE bs.show.id = :showId AND bs.activeLock = 1")
    long countActiveBookedSeatsByShowId(@Param("showId") Long showId);

    List<BookingSeat> findByBookingId(Long bookingId);
}
