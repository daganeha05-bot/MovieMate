package com.moviemate.repository;

import com.moviemate.entity.Movie;
import com.moviemate.entity.enums.MovieStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    Optional<Movie> findBySlug(String slug);
    boolean existsBySlug(String slug);

    List<Movie> findByStatusOrderByReleaseDateDesc(MovieStatus status);
    List<Movie> findByStatusNotOrderByReleaseDateDesc(MovieStatus status);
    List<Movie> findByTrendingTrueAndStatusNotOrderByRatingDesc(MovieStatus status);
    List<Movie> findByFeaturedTrueAndStatusNotOrderByRatingDesc(MovieStatus status);

    @Query("""
            SELECT m FROM Movie m
            WHERE m.status <> com.moviemate.entity.enums.MovieStatus.ARCHIVED
              AND (:status IS NULL OR m.status = :status)
              AND (:genre IS NULL OR LOWER(m.genre) LIKE LOWER(CONCAT('%', :genre, '%')))
              AND (:language IS NULL OR LOWER(m.language) = LOWER(:language))
              AND (:query IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(m.genre) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(m.castMembers) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(m.director) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY m.featured DESC, m.trending DESC, m.releaseDate DESC
            """)
    List<Movie> searchMovies(
            @Param("status") MovieStatus status,
            @Param("genre") String genre,
            @Param("language") String language,
            @Param("query") String query
    );

    @Query("SELECT DISTINCT m.genre FROM Movie m WHERE m.status <> com.moviemate.entity.enums.MovieStatus.ARCHIVED ORDER BY m.genre")
    List<String> findDistinctGenres();

    @Query("SELECT DISTINCT m.language FROM Movie m WHERE m.status <> com.moviemate.entity.enums.MovieStatus.ARCHIVED ORDER BY m.language")
    List<String> findDistinctLanguages();

    long countByStatus(MovieStatus status);
}
