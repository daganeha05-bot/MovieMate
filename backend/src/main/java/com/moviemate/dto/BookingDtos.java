package com.moviemate.dto;

import com.moviemate.entity.enums.BookingStatus;
import com.moviemate.entity.enums.PaymentMethod;
import com.moviemate.entity.enums.PaymentStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class BookingDtos {
    private BookingDtos() {}

    public record CheckoutRequest(
            @NotNull(message = "Show ID is required.")
            Long showId,

            @NotEmpty(message = "Please select at least one seat.")
            List<Long> seatIds,

            @NotNull(message = "Payment method is required.")
            PaymentMethod paymentMethod,

            /** Masked/demo reference text only (e.g., demo@upi, HDFC NetBanking, Visa ****4242). */
            String demoReference,

            /** "SUCCESS" or "FAILURE" for the clearly-labeled demo payment simulation. */
            String simulateOutcome
    ) {}

    public record BookingSeatInfo(
            Long seatId,
            String seatCode,
            String category,
            BigDecimal price
    ) {}

    public record PaymentInfo(
            String transactionRef,
            PaymentMethod paymentMethod,
            String maskedDetails,
            BigDecimal amount,
            PaymentStatus status,
            String failureReason,
            boolean demo,
            LocalDateTime createdAt
    ) {}

    public record BookingResponse(
            Long id,
            String bookingReference,
            Long userId,
            String customerName,
            String customerEmail,
            Long showId,
            Long movieId,
            String movieTitle,
            String moviePosterUrl,
            String movieLanguage,
            String movieCertification,
            Integer movieDurationMins,
            String theatreName,
            String city,
            String theatreAddress,
            String screenName,
            String format,
            LocalDate showDate,
            LocalTime startTime,
            List<BookingSeatInfo> seats,
            BigDecimal ticketSubtotal,
            BigDecimal convenienceFee,
            BigDecimal totalAmount,
            BookingStatus status,
            String qrPayload,
            boolean cancellable,
            String cancelRuleMessage,
            PaymentInfo payment,
            LocalDateTime createdAt,
            LocalDateTime cancelledAt
    ) {}

    public record CheckoutResultResponse(
            boolean success,
            String message,
            BookingResponse booking
    ) {}
}
