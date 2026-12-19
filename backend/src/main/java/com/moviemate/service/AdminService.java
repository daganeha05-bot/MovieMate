package com.moviemate.service;

import com.moviemate.dto.AdminDtos.*;
import com.moviemate.entity.Booking;
import com.moviemate.entity.enums.BookingStatus;
import com.moviemate.entity.enums.MovieStatus;
import com.moviemate.entity.enums.ShowStatus;
import com.moviemate.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class AdminService {

    private final MovieRepository movieRepository;
    private final TheatreRepository theatreRepository;
    private final ShowRepository showRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    public AdminService(
            MovieRepository movieRepository,
            TheatreRepository theatreRepository,
            ShowRepository showRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository
    ) {
        this.movieRepository = movieRepository;
        this.theatreRepository = theatreRepository;
        this.showRepository = showRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        long totalMovies = movieRepository.count();
        long nowShowing = movieRepository.countByStatus(MovieStatus.NOW_SHOWING);
        long comingSoon = movieRepository.countByStatus(MovieStatus.COMING_SOON);
        long totalTheatres = theatreRepository.count();
        long activeShows = showRepository.countByStatus(ShowStatus.ACTIVE);
        long totalUsers = userRepository.count();

        long totalBookings = bookingRepository.count();
        long confirmedBookings = bookingRepository.countByStatus(BookingStatus.CONFIRMED);
        long cancelledBookings = bookingRepository.countByStatus(BookingStatus.CANCELLED);
        long failedPayments = bookingRepository.countByStatus(BookingStatus.PAYMENT_FAILED);
        BigDecimal confirmedRevenue = bookingRepository.sumConfirmedRevenue();

        // Aggregate top movies from confirmed bookings
        Map<String, long[]> counts = new HashMap<>(); // [bookingCount, seatsSold]
        Map<String, BigDecimal> revenues = new HashMap<>();
        for (Booking b : bookingRepository.findAllWithDetails()) {
            if (b.getStatus() != BookingStatus.CONFIRMED) continue;
            String title = b.getShow().getMovie().getTitle();
            counts.computeIfAbsent(title, k -> new long[2]);
            counts.get(title)[0] += 1;
            counts.get(title)[1] += b.getBookingSeats().size();
            revenues.merge(title, b.getTotalAmount(), BigDecimal::add);
        }

        List<MovieRevenueItem> topMovies = revenues.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(5)
                .map(e -> {
                    long[] c = counts.get(e.getKey());
                    return new MovieRevenueItem(e.getKey(), c[0], c[1], e.getValue());
                })
                .toList();

        return new DashboardStatsResponse(
                totalMovies, nowShowing, comingSoon,
                totalTheatres, activeShows, totalUsers,
                totalBookings, confirmedBookings, cancelledBookings, failedPayments,
                confirmedRevenue, topMovies
        );
    }
}
