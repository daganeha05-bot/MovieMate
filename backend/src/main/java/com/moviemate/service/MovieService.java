package com.moviemate.service;

import com.moviemate.dto.MovieDtos.*;
import com.moviemate.entity.Movie;
import com.moviemate.entity.enums.MovieStatus;
import com.moviemate.exception.ResourceNotFoundException;
import com.moviemate.repository.MovieRepository;
import com.moviemate.repository.TheatreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class MovieService {

    private final MovieRepository movieRepository;
    private final TheatreRepository theatreRepository;

    public MovieService(MovieRepository movieRepository, TheatreRepository theatreRepository) {
        this.movieRepository = movieRepository;
        this.theatreRepository = theatreRepository;
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> listMovies(MovieStatus status, String genre, String language, String query) {
        String cleanGenre = blankToNull(genre);
        String cleanLang = blankToNull(language);
        String cleanQuery = blankToNull(query);
        return movieRepository.searchMovies(status, cleanGenre, cleanLang, cleanQuery)
                .stream()
                .map(MovieResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> getAllForAdmin() {
        return movieRepository.findAll().stream()
                .sorted(Comparator.comparing(Movie::getReleaseDate).reversed())
                .map(MovieResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> getTrendingMovies() {
        return movieRepository.findByTrendingTrueAndStatusNotOrderByRatingDesc(MovieStatus.ARCHIVED)
                .stream()
                .map(MovieResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> getFeaturedMovies() {
        return movieRepository.findByFeaturedTrueAndStatusNotOrderByRatingDesc(MovieStatus.ARCHIVED)
                .stream()
                .map(MovieResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MovieResponse getMovieById(Long id) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found."));
        return MovieResponse.from(movie);
    }

    @Transactional(readOnly = true)
    public CatalogFiltersResponse getFilters() {
        Set<String> genreTokens = new TreeSet<>();
        for (String raw : movieRepository.findDistinctGenres()) {
            for (String token : raw.split(",")) {
                String trimmed = token.trim();
                if (!trimmed.isEmpty()) {
                    genreTokens.add(trimmed);
                }
            }
        }
        return new CatalogFiltersResponse(
                new ArrayList<>(genreTokens),
                movieRepository.findDistinctLanguages(),
                theatreRepository.findDistinctCities()
        );
    }

    @Transactional
    public MovieResponse createMovie(MovieRequest req) {
        Movie movie = new Movie();
        applyRequest(movie, req);
        movie.setSlug(generateUniqueSlug(req.title(), null));
        return MovieResponse.from(movieRepository.save(movie));
    }

    @Transactional
    public MovieResponse updateMovie(Long id, MovieRequest req) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found."));
        String oldTitle = movie.getTitle();
        applyRequest(movie, req);
        if (!oldTitle.equalsIgnoreCase(req.title().trim())) {
            movie.setSlug(generateUniqueSlug(req.title(), movie.getId()));
        }
        return MovieResponse.from(movieRepository.save(movie));
    }

    @Transactional
    public void deleteMovie(Long id) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found."));
        movieRepository.delete(movie);
    }

    private void applyRequest(Movie m, MovieRequest req) {
        m.setTitle(req.title().trim());
        m.setDescription(req.description().trim());
        m.setGenre(req.genre().trim());
        m.setLanguage(req.language().trim());
        m.setDurationMins(req.durationMins());
        m.setCertification(blankToNull(req.certification()) != null ? req.certification().trim() : "UA");
        m.setRating(req.rating() != null ? req.rating() : BigDecimal.valueOf(7.5));
        m.setReleaseDate(req.releaseDate());
        m.setStatus(req.status());
        m.setTrending(req.trending());
        m.setFeatured(req.featured());
        m.setDirector(blankToNull(req.director()));
        m.setCastMembers(blankToNull(req.castMembers()));
        m.setTrailerUrl(blankToNull(req.trailerUrl()));
        m.setPosterUrl(blankToNull(req.posterUrl()));
        m.setBannerUrl(blankToNull(req.bannerUrl()));
    }

    private String generateUniqueSlug(String title, Long currentId) {
        String base = title.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.isEmpty()) base = "movie";
        String candidate = base;
        int suffix = 2;
        while (true) {
            Optional<Movie> existing = movieRepository.findBySlug(candidate);
            if (existing.isEmpty() || (currentId != null && existing.get().getId().equals(currentId))) {
                return candidate;
            }
            candidate = base + "-" + suffix++;
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}
