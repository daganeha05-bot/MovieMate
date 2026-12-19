package com.moviemate.dto;

import java.math.BigDecimal;
import java.util.List;

public final class AdminDtos {
    private AdminDtos() {}

    public record DashboardStatsResponse(
            long totalMovies,
            long nowShowingMovies,
            long comingSoonMovies,
            long totalTheatres,
            long activeShows,
            long totalUsers,
            long totalBookings,
            long confirmedBookings,
            long cancelledBookings,
            long failedPayments,
            BigDecimal confirmedRevenue,
            List<MovieRevenueItem> topMovies
    ) {}

    public record MovieRevenueItem(
            String movieTitle,
            long bookingCount,
            long seatsSold,
            BigDecimal revenue
    ) {}
}
