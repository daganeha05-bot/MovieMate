package com.moviemate.controller;

import com.moviemate.dto.AdminDtos.DashboardStatsResponse;
import com.moviemate.dto.BookingDtos.BookingResponse;
import com.moviemate.dto.MovieDtos.*;
import com.moviemate.dto.ShowDtos.*;
import com.moviemate.dto.TheatreDtos.*;
import com.moviemate.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final MovieService movieService;
    private final TheatreService theatreService;
    private final ShowService showService;
    private final BookingService bookingService;

    public AdminController(
            AdminService adminService,
            MovieService movieService,
            TheatreService theatreService,
            ShowService showService,
            BookingService bookingService
    ) {
        this.adminService = adminService;
        this.movieService = movieService;
        this.theatreService = theatreService;
        this.showService = showService;
        this.bookingService = bookingService;
    }

    // Dashboard stats
    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsResponse> stats() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    // Movies CRUD
    @GetMapping("/movies")
    public ResponseEntity<List<MovieResponse>> listMovies() {
        return ResponseEntity.ok(movieService.getAllForAdmin());
    }

    @PostMapping("/movies")
    public ResponseEntity<MovieResponse> createMovie(@Valid @RequestBody MovieRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(movieService.createMovie(request));
    }

    @PutMapping("/movies/{id}")
    public ResponseEntity<MovieResponse> updateMovie(
            @PathVariable Long id,
            @Valid @RequestBody MovieRequest request
    ) {
        return ResponseEntity.ok(movieService.updateMovie(id, request));
    }

    @DeleteMapping("/movies/{id}")
    public ResponseEntity<Map<String, String>> deleteMovie(@PathVariable Long id) {
        movieService.deleteMovie(id);
        return ResponseEntity.ok(Map.of("message", "Movie deleted successfully."));
    }

    // Theatres & Screens
    @GetMapping("/theatres")
    public ResponseEntity<List<TheatreResponse>> listTheatres() {
        return ResponseEntity.ok(theatreService.listTheatres(null));
    }

    @PostMapping("/theatres")
    public ResponseEntity<TheatreResponse> createTheatre(@Valid @RequestBody TheatreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(theatreService.createTheatre(request));
    }

    @DeleteMapping("/theatres/{id}")
    public ResponseEntity<Map<String, String>> deleteTheatre(@PathVariable Long id) {
        theatreService.deleteTheatre(id);
        return ResponseEntity.ok(Map.of("message", "Theatre deleted successfully."));
    }

    @GetMapping("/screens")
    public ResponseEntity<List<ScreenResponse>> listScreens() {
        return ResponseEntity.ok(theatreService.listAllScreens());
    }

    @PostMapping("/screens")
    public ResponseEntity<ScreenResponse> createScreen(@Valid @RequestBody ScreenRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(theatreService.createScreenWithSeats(request));
    }

    // Shows & Seat Pricing
    @GetMapping("/shows")
    public ResponseEntity<List<ShowSummaryResponse>> listShows() {
        return ResponseEntity.ok(showService.getAllShowsForAdmin());
    }

    @PostMapping("/shows")
    public ResponseEntity<ShowSummaryResponse> createShow(@Valid @RequestBody ShowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(showService.createShow(request));
    }

    @PatchMapping("/shows/{id}/prices")
    public ResponseEntity<ShowSummaryResponse> updateShowPrices(
            @PathVariable Long id,
            @Valid @RequestBody ShowPriceUpdateRequest request
    ) {
        return ResponseEntity.ok(showService.updateShowPrices(id, request));
    }

    @DeleteMapping("/shows/{id}")
    public ResponseEntity<Map<String, String>> deleteShow(@PathVariable Long id) {
        showService.deleteOrCancelShow(id);
        return ResponseEntity.ok(Map.of("message", "Showtime removed or cancelled."));
    }

    // Bookings
    @GetMapping("/bookings")
    public ResponseEntity<List<BookingResponse>> listBookings() {
        return ResponseEntity.ok(bookingService.getAllBookingsForAdmin());
    }
}
