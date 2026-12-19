package com.moviemate.dto;

import com.moviemate.entity.enums.SeatCategory;
import com.moviemate.entity.enums.ShowStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ShowDtos {
    private ShowDtos() {}

    public record ShowRequest(
            @NotNull(message = "Movie is required.")
            Long movieId,

            @NotNull(message = "Screen is required.")
            Long screenId,

            @NotNull(message = "Show date is required.")
            LocalDate showDate,

            @NotNull(message = "Start time is required.")
            LocalTime startTime,

            @NotNull(message = "Regular price is required.")
            @DecimalMin(value = "50.00", message = "Regular price must be at least ₹50.")
            BigDecimal regularPrice,

            @NotNull(message = "Premium price is required.")
            @DecimalMin(value = "50.00", message = "Premium price must be at least ₹50.")
            BigDecimal premiumPrice,

            @NotNull(message = "Recliner price is required.")
            @DecimalMin(value = "50.00", message = "Recliner price must be at least ₹50.")
            BigDecimal reclinerPrice
    ) {}

    public record ShowPriceUpdateRequest(
            @NotNull @DecimalMin("50.00") BigDecimal regularPrice,
            @NotNull @DecimalMin("50.00") BigDecimal premiumPrice,
            @NotNull @DecimalMin("50.00") BigDecimal reclinerPrice
    ) {}

    public record ShowSummaryResponse(
            Long id,
            Long movieId,
            String movieTitle,
            Long theatreId,
            String theatreName,
            String city,
            String theatreAddress,
            Long screenId,
            String screenName,
            String format,
            LocalDate showDate,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal regularPrice,
            BigDecimal premiumPrice,
            BigDecimal reclinerPrice,
            Integer totalSeats,
            Integer availableSeats,
            ShowStatus status
    ) {}

    public record TheatreShowGroupResponse(
            Long theatreId,
            String theatreName,
            String city,
            String address,
            String amenities,
            List<ShowSummaryResponse> shows
    ) {}

    public record MovieShowsResponse(
            Long movieId,
            String movieTitle,
            List<String> availableCities,
            List<LocalDate> availableDates,
            String selectedCity,
            LocalDate selectedDate,
            List<TheatreShowGroupResponse> theatres
    ) {}

    public record SeatItemResponse(
            Long id,
            String rowLabel,
            Integer seatNumber,
            String seatCode,
            SeatCategory category,
            BigDecimal price,
            boolean booked
    ) {}

    public record SeatLayoutResponse(
            ShowSummaryResponse show,
            String moviePosterUrl,
            String movieCertification,
            String movieLanguage,
            Integer movieDurationMins,
            BigDecimal convenienceFeePerSeat,
            Integer maxSeatsPerBooking,
            Integer totalRows,
            Integer seatsPerRow,
            List<SeatItemResponse> seats
    ) {}
}
