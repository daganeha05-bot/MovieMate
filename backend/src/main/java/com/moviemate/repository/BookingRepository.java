package com.moviemate.repository;

import com.moviemate.entity.Booking;
import com.moviemate.entity.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.user
            JOIN FETCH b.show s
            JOIN FETCH s.movie
            JOIN FETCH s.screen sc
            JOIN FETCH sc.theatre
            LEFT JOIN FETCH b.bookingSeats bs
            LEFT JOIN FETCH bs.seat
            LEFT JOIN FETCH b.payment
            WHERE b.bookingReference = :ref
            """)
    Optional<Booking> findByBookingReferenceWithDetails(@Param("ref") String reference);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.user
            JOIN FETCH b.show s
            JOIN FETCH s.movie
            JOIN FETCH s.screen sc
            JOIN FETCH sc.theatre
            LEFT JOIN FETCH b.bookingSeats bs
            LEFT JOIN FETCH bs.seat
            LEFT JOIN FETCH b.payment
            WHERE b.user.id = :userId
            ORDER BY b.createdAt DESC
            """)
    List<Booking> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.user
            JOIN FETCH b.show s
            JOIN FETCH s.movie
            JOIN FETCH s.screen sc
            JOIN FETCH sc.theatre
            LEFT JOIN FETCH b.bookingSeats bs
            LEFT JOIN FETCH bs.seat
            LEFT JOIN FETCH b.payment
            ORDER BY b.createdAt DESC
            """)
    List<Booking> findAllWithDetails();

    long countByStatus(BookingStatus status);

    @Query("SELECT COALESCE(SUM(b.totalAmount), 0) FROM Booking b WHERE b.status = com.moviemate.entity.enums.BookingStatus.CONFIRMED")
    BigDecimal sumConfirmedRevenue();
}
