package com.moviemate.controller;

import com.moviemate.dto.MovieDtos.*;
import com.moviemate.dto.ShowDtos.MovieShowsResponse;
import com.moviemate.entity.enums.MovieStatus;
import com.moviemate.service.MovieService;
import com.moviemate.service.ShowService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;
    private final ShowService showService;

    public MovieController(MovieService movieService, ShowService showService) {
        this.movieService = movieService;
        this.showService = showService;
    }

    @GetMapping
    public ResponseEntity<List<MovieResponse>> listMovies(
            @RequestParam(required = false) MovieStatus status,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String language,
            @RequestParam(required = false, name = "q") String query
    ) {
        return ResponseEntity.ok(movieService.listMovies(status, genre, language, query));
    }

    @GetMapping("/trending")
    public ResponseEntity<List<MovieResponse>> trending() {
        return ResponseEntity.ok(movieService.getTrendingMovies());
    }

    @GetMapping("/featured")
    public ResponseEntity<List<MovieResponse>> featured() {
        return ResponseEntity.ok(movieService.getFeaturedMovies());
    }

    @GetMapping("/filters")
    public ResponseEntity<CatalogFiltersResponse> filters() {
        return ResponseEntity.ok(movieService.getFilters());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MovieResponse> getMovie(@PathVariable Long id) {
        return ResponseEntity.ok(movieService.getMovieById(id));
    }

    @GetMapping("/{id}/shows")
    public ResponseEntity<MovieShowsResponse> getMovieShows(
            @PathVariable Long id,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(showService.getMovieShows(id, city, date));
    }
}
