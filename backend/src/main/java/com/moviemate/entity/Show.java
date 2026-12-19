package com.moviemate.entity;

import com.moviemate.entity.enums.SeatCategory;
import com.moviemate.entity.enums.ShowStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "shows",
        uniqueConstraints = @UniqueConstraint(name = "uk_shows_screen_slot", columnNames = {"screen_id", "show_date", "start_time"}),
        indexes = {
                @Index(name = "idx_shows_movie_date", columnList = "movie_id,show_date"),
                @Index(name = "idx_shows_date", columnList = "show_date"),
                @Index(name = "idx_shows_status", columnList = "status")
        })
public class Show {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "screen_id", nullable = false)
    private Screen screen;

    @Column(name = "show_date", nullable = false)
    private LocalDate showDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "regular_price", nullable = false, precision = 8, scale = 2)
    private BigDecimal regularPrice;

    @Column(name = "premium_price", nullable = false, precision = 8, scale = 2)
    private BigDecimal premiumPrice;

    @Column(name = "recliner_price", nullable = false, precision = 8, scale = 2)
    private BigDecimal reclinerPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShowStatus status = ShowStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Show() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public BigDecimal getPriceForCategory(SeatCategory category) {
        return switch (category) {
            case REGULAR -> regularPrice;
            case PREMIUM -> premiumPrice;
            case RECLINER -> reclinerPrice;
        };
    }

    public Long getId() { return id; }
    public Movie getMovie() { return movie; }
    public void setMovie(Movie movie) { this.movie = movie; }
    public Screen getScreen() { return screen; }
    public void setScreen(Screen screen) { this.screen = screen; }
    public LocalDate getShowDate() { return showDate; }
    public void setShowDate(LocalDate showDate) { this.showDate = showDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public BigDecimal getRegularPrice() { return regularPrice; }
    public void setRegularPrice(BigDecimal regularPrice) { this.regularPrice = regularPrice; }
    public BigDecimal getPremiumPrice() { return premiumPrice; }
    public void setPremiumPrice(BigDecimal premiumPrice) { this.premiumPrice = premiumPrice; }
    public BigDecimal getReclinerPrice() { return reclinerPrice; }
    public void setReclinerPrice(BigDecimal reclinerPrice) { this.reclinerPrice = reclinerPrice; }
    public ShowStatus getStatus() { return status; }
    public void setStatus(ShowStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
