package com.moviemate;

import com.moviemate.dto.BookingDtos.CheckoutRequest;
import com.moviemate.dto.BookingDtos.CheckoutResultResponse;
import com.moviemate.entity.*;
import com.moviemate.entity.enums.*;
import com.moviemate.exception.ConflictException;
import com.moviemate.repository.BookingRepository;
import com.moviemate.repository.BookingSeatRepository;
import com.moviemate.repository.SeatRepository;
import com.moviemate.repository.ShowRepository;
import com.moviemate.service.AuthService;
import com.moviemate.service.BookingService;
import com.moviemate.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private BookingSeatRepository bookingSeatRepository;
    @Mock private ShowRepository showRepository;
    @Mock private SeatRepository seatRepository;
    @Mock private AuthService authService;

    private BookingService bookingService;
    private User user;
    private Show show;
    private Seat seatE5;
    private Seat seatE6;

    @BeforeEach
    void setup() {
        bookingService = new BookingService(
                bookingRepository, bookingSeatRepository, showRepository, seatRepository,
                authService, new PaymentService(), 10, new BigDecimal("30.00"), 120
        );

        user = new User();
        user.setFullName("Aarav Test");
        user.setEmail("aarav@test.local");

        Movie movie = new Movie();
        movie.setTitle("Crimson Horizon");
        movie.setLanguage("English");
        movie.setCertification("UA");
        movie.setDurationMins(148);

        Theatre theatre = new Theatre();
        theatre.setName("CineLux IMAX");
        theatre.setCity("Bengaluru");
        theatre.setAddress("MG Road");

        Screen screen = new Screen();
        screen.setTheatre(theatre);
        screen.setName("Audi 1");
        screen.setFormat("IMAX");

        show = new Show();
        show.setMovie(movie);
        show.setScreen(screen);
        show.setShowDate(LocalDate.now().plusDays(1));
        show.setStartTime(LocalTime.of(19, 30));
        show.setRegularPrice(new BigDecimal("250.00"));
        show.setPremiumPrice(new BigDecimal("380.00"));
        show.setReclinerPrice(new BigDecimal("550.00"));
        show.setStatus(ShowStatus.ACTIVE);

        seatE5 = makeSeat("E", 5, SeatCategory.PREMIUM, screen);
        seatE6 = makeSeat("E", 6, SeatCategory.RECLINER, screen);
    }

    private Seat makeSeat(String row, int num, SeatCategory cat, Screen screen) {
        Seat s = new Seat();
        s.setScreen(screen);
        s.setRowLabel(row);
        s.setSeatNumber(num);
        s.setSeatCode(row + num);
        s.setCategory(cat);
        return s;
    }

    @Test
    void checkoutSuccessLocksSeatsAndComputesAuthoritativeTotals() {
        when(authService.requireUser(1L)).thenReturn(user);
        when(showRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(show));
        when(seatRepository.findByIdInAndScreenId(any(), any())).thenReturn(new java.util.ArrayList<>(List.of(seatE5, seatE6)));
        when(bookingSeatRepository.findConflictingSeatCodes(any(), any())).thenReturn(List.of());
        when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        CheckoutRequest req = new CheckoutRequest(10L, List.of(101L, 102L), PaymentMethod.UPI, "test@demo", "SUCCESS");
        CheckoutResultResponse result = bookingService.checkout(1L, req);

        assertTrue(result.success());
        assertEquals(BookingStatus.CONFIRMED, result.booking().status());
        // 380 + 550 = 930 subtotal; 30 * 2 = 60 fee; total = 990
        assertEquals(new BigDecimal("930.00"), result.booking().ticketSubtotal());
        assertEquals(new BigDecimal("60.00"), result.booking().convenienceFee());
        assertEquals(new BigDecimal("990.00"), result.booking().totalAmount());
        assertEquals(PaymentStatus.SUCCESS, result.booking().payment().status());
        assertTrue(result.booking().qrPayload().startsWith("MOVIEMATE|"));
    }

    @Test
    void checkoutFailureDoesNotLockSeats() {
        when(authService.requireUser(1L)).thenReturn(user);
        when(showRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(show));
        when(seatRepository.findByIdInAndScreenId(any(), any())).thenReturn(new java.util.ArrayList<>(List.of(seatE5)));
        when(bookingSeatRepository.findConflictingSeatCodes(any(), any())).thenReturn(List.of());
        final Booking[] savedHolder = new Booking[1];
        when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(inv -> {
            savedHolder[0] = inv.getArgument(0);
            return savedHolder[0];
        });

        CheckoutRequest req = new CheckoutRequest(10L, List.of(101L), PaymentMethod.CARD, "4242", "FAILURE");
        CheckoutResultResponse result = bookingService.checkout(1L, req);

        assertFalse(result.success());
        assertEquals(BookingStatus.PAYMENT_FAILED, result.booking().status());
        assertEquals(PaymentStatus.FAILED, result.booking().payment().status());
        assertNull(savedHolder[0].getBookingSeats().getFirst().getActiveLock());
    }

    @Test
    void duplicateSeatBookingThrowsConflict() {
        when(authService.requireUser(1L)).thenReturn(user);
        when(showRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(show));
        when(seatRepository.findByIdInAndScreenId(any(), any())).thenReturn(new java.util.ArrayList<>(List.of(seatE5)));
        when(bookingSeatRepository.findConflictingSeatCodes(any(), any())).thenReturn(List.of("E5"));

        CheckoutRequest req = new CheckoutRequest(10L, List.of(101L), PaymentMethod.UPI, "test@demo", "SUCCESS");
        assertThrows(ConflictException.class, () -> bookingService.checkout(1L, req));
        verify(bookingRepository, never()).saveAndFlush(any());
    }
}
