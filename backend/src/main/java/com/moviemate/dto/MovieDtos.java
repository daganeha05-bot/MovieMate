package com.moviemate.dto;

import com.moviemate.entity.Movie;
import com.moviemate.entity.enums.MovieStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class MovieDtos {
    private MovieDtos() {}

    public record MovieRequest(
            @NotBlank(message = "Title is required.")
            @Size(max = 180)
            String title,

            @NotBlank(message = "Description is required.")
            @Size(max = 3000)
            String description,

            @NotBlank(message = "Genre is required.")
            @Size(max = 80)
            String genre,

            @NotBlank(message = "Language is required.")
            @Size(max = 50)
            String language,

            @NotNull(message = "Duration is required.")
            @Min(value = 30, message = "Duration must be at least 30 minutes.")
            @Max(value = 400, message = "Duration cannot exceed 400 minutes.")
            Integer durationMins,

            @Size(max = 12)
            String certification,

            @DecimalMin(value = "0.0", message = "Rating must be between 0 and 10.")
            @DecimalMax(value = "10.0", message = "Rating must be between 0 and 10.")
            BigDecimal rating,

            @NotNull(message = "Release date is required.")
            LocalDate releaseDate,

            @NotNull(message = "Status is required.")
            MovieStatus status,

            boolean trending,
            boolean featured,

            @Size(max = 120)
            String director,

            @Size(max = 500)
            String castMembers,

            @Size(max = 500)
            String trailerUrl,

            @Size(max = 500)
            String posterUrl,

            @Size(max = 500)
            String bannerUrl
    ) {}

    public record MovieResponse(
            Long id,
            String title,
            String slug,
            String description,
            String genre,
            String language,
            Integer durationMins,
            String certification,
            BigDecimal rating,
            LocalDate releaseDate,
            MovieStatus status,
            boolean trending,
            boolean featured,
            String director,
            String castMembers,
            String trailerUrl,
            String posterUrl,
            String bannerUrl
    ) {
        public static MovieResponse from(Movie m) {
            return new MovieResponse(
                    m.getId(), m.getTitle(), m.getSlug(), m.getDescription(),
                    m.getGenre(), m.getLanguage(), m.getDurationMins(),
                    m.getCertification(), m.getRating(), m.getReleaseDate(),
                    m.getStatus(), m.isTrending(), m.isFeatured(),
                    m.getDirector(), m.getCastMembers(), m.getTrailerUrl(),
                    m.getPosterUrl(), m.getBannerUrl()
            );
        }
    }

    public record CatalogFiltersResponse(
            java.util.List<String> genres,
            java.util.List<String> languages,
            java.util.List<String> cities
    ) {}
}
