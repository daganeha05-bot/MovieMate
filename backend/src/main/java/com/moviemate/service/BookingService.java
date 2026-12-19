package com.moviemate.service;

import com.moviemate.dto.BookingDtos.*;
import com.moviemate.entity.*;
import com.moviemate.entity.enums.BookingStatus;
import com.moviemate.entity.enums.PaymentStatus;
import com.moviemate.entity.enums.ShowStatus;
import com.moviemate.exception.BadRequestException;
import com.moviemate.exception.ConflictException;
import com.moviemate.exception.ResourceNotFoundException;
import com.moviemate.exception.UnauthorizedException;
import com.moviemate.repository.BookingRepository;
import com.moviemate.repository.BookingSeatRepository;
import com.moviemate.repository.SeatRepository;
import com.moviemate.repository.ShowRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private static final Byte LOCK_ACTIVE = (byte) 1;

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final AuthService authService;
    private final PaymentService paymentService;
    private final int maxSeatsPerBooking;
    private final BigDecimal convenienceFeePerSeat;
    private final long cancelCutoffMinutes;

    public BookingService(
            BookingRepository bookingRepository,
            BookingSeatRepository bookingSeatRepository,
            ShowRepository showRepository,
            SeatRepository seatRepository,
            AuthService authService,
            PaymentService paymentService,
            @Value("${moviemate.booking.max-seats:10}") int maxSeatsPerBooking,
            @Value("${moviemate.booking.convenience-fee-per-seat:30.00}") BigDecimal convenienceFeePerSeat,
            @Value("${moviemate.booking.cancel-cutoff-minutes:120}") long cancelCutoffMinutes
    ) {
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
        this.authService = authService;
        this.paymentService = paymentService;
        this.maxSeatsPerBooking = maxSeatsPerBooking;
        this.convenienceFeePerSeat = convenienceFeePerSeat;
        this.cancelCutoffMinutes = cancelCutoffMinutes;
    }

    /**
     * Transactional checkout with two layers of double-booking protection:
     *   1. PESSIMISTIC_WRITE row lock on the Show row serializes concurrent requests for the same showtime.
     *   2. MySQL UNIQUE index uk_booking_seats_active_lock (show_id, seat_id, active_lock) enforces uniqueness at DB level.
     */
    @Transactional
    public CheckoutResultResponse checkout(Long userId, CheckoutRequest request) {
        User user = authService.requireUser(userId);

        // Deduplicate requested seat IDs
        List<Long> uniqueSeatIds = request.seatIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (uniqueSeatIds.isEmpty()) {
            throw new BadRequestException("Please select at least one seat.");
        }
        if (uniqueSeatIds.size() > maxSeatsPerBooking) {
            throw new BadRequestException("You can book at most " + maxSeatsPerBooking + " seats in one transaction.");
        }

        // Acquire pessimistic write lock on the show row
        Show show = showRepository.findByIdForUpdate(request.showId())
                .orElseThrow(() -> new ResourceNotFoundException("Showtime not found."));

        if (show.getStatus() != ShowStatus.ACTIVE) {
            throw new BadRequestException("This showtime is no longer available for booking.");
        }
        LocalDateTime showStart = LocalDateTime.of(show.getShowDate(), show.getStartTime());
        if (showStart.isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This showtime has already started or ended.");
        }

        // Validate all requested seats belong to this show's screen
        List<Seat> seats = seatRepository.findByIdInAndScreenId(uniqueSeatIds, show.getScreen().getId());
        if (seats.size() != uniqueSeatIds.size()) {
            throw new BadRequestException("One or more selected seats are invalid for this screen.");
        }
        seats.sort(Comparator.comparing(Seat::getRowLabel).thenComparing(Seat::getSeatNumber));

        // Recheck seat availability inside the locked transaction
        List<String> alreadyBooked = bookingSeatRepository.findConflictingSeatCodes(show.getId(), uniqueSeatIds);
        if (!alreadyBooked.isEmpty()) {
            throw new ConflictException(
                    "Seat(s) " + String.join(", ", alreadyBooked) + " are already booked. Please choose other seats."
            );
        }

        // Authoritative server-side price calculation (never trusts frontend totals)
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Seat seat : seats) {
            subtotal = subtotal.add(show.getPriceForCategory(seat.getCategory()));
        }
        BigDecimal convenienceFee = convenienceFeePerSeat
                .multiply(BigDecimal.valueOf(seats.size()))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(convenienceFee).setScale(2, RoundingMode.HALF_UP);

        boolean shouldSucceed = !"FAILURE".equalsIgnoreCase(request.simulateOutcome());

        Booking booking = new Booking();
        booking.setBookingReference(generateBookingReference());
        booking.setUser(user);
        booking.setShow(show);
        booking.setTicketSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        booking.setConvenienceFee(convenienceFee);
        booking.setTotalAmount(totalAmount);
        booking.setStatus(shouldSucceed ? BookingStatus.CONFIRMED : BookingStatus.PAYMENT_FAILED);

        String seatCodes = seats.stream().map(Seat::getSeatCode).collect(Collectors.joining(","));
        booking.setQrPayload("MOVIEMATE|" + booking.getBookingReference()
                + "|SHOW:" + show.getId()
                + "|SEATS:" + seatCodes
                + "|DATE:" + show.getShowDate()
                + " " + show.getStartTime());

        List<BookingSeat> bookingSeats = new ArrayList<>(seats.size());
        for (Seat seat : seats) {
            BookingSeat bs = new BookingSeat();
            bs.setBooking(booking);
            bs.setShow(show);
            bs.setSeat(seat);
            bs.setSeatPrice(show.getPriceForCategory(seat.getCategory()));
            // Only lock seats if payment succeeded; failed attempts leave seats immediately free!
            bs.setActiveLock(shouldSucceed ? LOCK_ACTIVE : null);
            bookingSeats.add(bs);
        }
        booking.setBookingSeats(bookingSeats);

        Payment payment = paymentService.processSimulatedPayment(
                booking, request.paymentMethod(), request.demoReference(), shouldSucceed
        );
        booking.setPayment(payment);

        // Save and flush immediately so any DB unique constraint violation surfaces inside this call
        Booking saved = bookingRepository.saveAndFlush(booking);
        BookingResponse responseDto = toResponse(saved);

        if (shouldSucceed) {
            return new CheckoutResultResponse(true, "Booking confirmed! Your tickets are ready.", responseDto);
        } else {
            return new CheckoutResultResponse(false,
                    payment.getFailureReason() + " No seats were locked. You can retry payment now.",
                    responseDto);
        }
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getUserBookings(Long userId) {
        return bookingRepository.findByUserIdWithDetails(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookingsForAdmin() {
        return bookingRepository.findAllWithDetails().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingByReference(String reference, Long requesterUserId, boolean isAdmin) {
        Booking booking = bookingRepository.findByBookingReferenceWithDetails(reference.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));

        if (!isAdmin && !booking.getUser().getId().equals(requesterUserId)) {
            throw new UnauthorizedException("You do not have permission to view this booking.");
        }
        return toResponse(booking);
    }

    @Transactional
    public BookingResponse cancelBooking(String reference, Long requesterUserId, boolean isAdmin) {
        Booking booking = bookingRepository.findByBookingReferenceWithDetails(reference.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));

        if (!isAdmin && !booking.getUser().getId().equals(requesterUserId)) {
            throw new UnauthorizedException("You do not have permission to cancel this booking.");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Only confirmed bookings can be cancelled.");
        }

        LocalDateTime showStart = LocalDateTime.of(booking.getShow().getShowDate(), booking.getShow().getStartTime());
        long minutesUntilShow = Duration.between(LocalDateTime.now(), showStart).toMinutes();
        if (!isAdmin && minutesUntilShow < cancelCutoffMinutes) {
            throw new BadRequestException(
                    "Bookings can only be cancelled at least " + cancelCutoffMinutes + " minutes before showtime."
            );
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        // Release seat locks immediately so other users can book them
        for (BookingSeat bs : booking.getBookingSeats()) {
            bs.setActiveLock(null);
        }
        if (booking.getPayment() != null && booking.getPayment().getStatus() == PaymentStatus.SUCCESS) {
            booking.getPayment().setStatus(PaymentStatus.REFUNDED);
        }

        return toResponse(bookingRepository.saveAndFlush(booking));
    }

    private BookingResponse toResponse(Booking b) {
        Show show = b.getShow();
        Movie movie = show.getMovie();
        Screen screen = show.getScreen();
        Theatre theatre = screen.getTheatre();

        List<BookingSeatInfo> seatInfos = b.getBookingSeats().stream()
                .sorted(Comparator.comparing((BookingSeat bs) -> bs.getSeat().getRowLabel())
                        .thenComparing(bs -> bs.getSeat().getSeatNumber()))
                .map(bs -> new BookingSeatInfo(
                        bs.getSeat().getId(),
                        bs.getSeat().getSeatCode(),
                        bs.getSeat().getCategory().name(),
                        bs.getSeatPrice()
                ))
                .toList();

        PaymentInfo paymentInfo = null;
        if (b.getPayment() != null) {
            Payment p = b.getPayment();
            paymentInfo = new PaymentInfo(
                    p.getTransactionRef(),
                    p.getPaymentMethod(),
                    p.getMaskedDetails(),
                    p.getAmount(),
                    p.getStatus(),
                    p.getFailureReason(),
                    p.isDemo(),
                    p.getCreatedAt()
            );
        }

        LocalDateTime showStart = LocalDateTime.of(show.getShowDate(), show.getStartTime());
        long minutesUntilShow = Duration.between(LocalDateTime.now(), showStart).toMinutes();
        boolean cancellable = b.getStatus() == BookingStatus.CONFIRMED && minutesUntilShow >= cancelCutoffMinutes;
        String cancelRuleMsg = "Free demo cancellation up to " + (cancelCutoffMinutes / 60) + " hour(s) before showtime.";

        return new BookingResponse(
                b.getId(),
                b.getBookingReference(),
                b.getUser().getId(),
                b.getUser().getFullName(),
                b.getUser().getEmail(),
                show.getId(),
                movie.getId(),
                movie.getTitle(),
                movie.getPosterUrl(),
                movie.getLanguage(),
                movie.getCertification(),
                movie.getDurationMins(),
                theatre.getName(),
                theatre.getCity(),
                theatre.getAddress(),
                screen.getName(),
                screen.getFormat(),
                show.getShowDate(),
                show.getStartTime(),
                seatInfos,
                b.getTicketSubtotal(),
                b.getConvenienceFee(),
                b.getTotalAmount(),
                b.getStatus(),
                b.getQrPayload(),
                cancellable,
                cancelRuleMsg,
                paymentInfo,
                b.getCreatedAt(),
                b.getCancelledAt()
        );
    }

    private String generateBookingReference() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        return "MM-" + datePart + "-" + PaymentService.randomCode(6);
    }
}
