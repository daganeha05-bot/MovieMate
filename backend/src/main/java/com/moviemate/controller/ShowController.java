package com.moviemate.controller;

import com.moviemate.dto.ShowDtos.SeatLayoutResponse;
import com.moviemate.service.ShowService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/shows")
public class ShowController {

    private final ShowService showService;

    public ShowController(ShowService showService) {
        this.showService = showService;
    }

    @GetMapping("/{showId}/seats")
    public ResponseEntity<SeatLayoutResponse> getSeats(@PathVariable Long showId) {
        return ResponseEntity.ok(showService.getSeatLayout(showId));
    }
}
