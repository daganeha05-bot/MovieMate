package com.moviemate.controller;

import com.moviemate.dto.BookingDtos.*;
import com.moviemate.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutResultResponse> checkout(
            @Valid @RequestBody CheckoutRequest request,
            Authentication authentication
    ) {
        Long userId = AuthController.extractUserId(authentication);
        CheckoutResultResponse result = bookingService.checkout(userId, request);
        HttpStatus status = result.success() ? HttpStatus.CREATED : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(status).body(result);
    }

    @GetMapping("/my")
    public ResponseEntity<List<BookingResponse>> myBookings(Authentication authentication) {
        Long userId = AuthController.extractUserId(authentication);
        return ResponseEntity.ok(bookingService.getUserBookings(userId));
    }

    @GetMapping("/{bookingReference}")
    public ResponseEntity<BookingResponse> getBooking(
            @PathVariable String bookingReference,
            Authentication authentication
    ) {
        Long userId = AuthController.extractUserId(authentication);
        boolean isAdmin = AuthController.isAdmin(authentication);
        return ResponseEntity.ok(bookingService.getBookingByReference(bookingReference, userId, isAdmin));
    }

    @PostMapping("/{bookingReference}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable String bookingReference,
            Authentication authentication
    ) {
        Long userId = AuthController.extractUserId(authentication);
        boolean isAdmin = AuthController.isAdmin(authentication);
        return ResponseEntity.ok(bookingService.cancelBooking(bookingReference, userId, isAdmin));
    }
}
