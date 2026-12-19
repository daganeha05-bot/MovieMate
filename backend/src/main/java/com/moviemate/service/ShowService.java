package com.moviemate.service;

import com.moviemate.dto.ShowDtos.*;
import com.moviemate.entity.*;
import com.moviemate.entity.enums.ShowStatus;
import com.moviemate.exception.BadRequestException;
import com.moviemate.exception.ConflictException;
import com.moviemate.exception.ResourceNotFoundException;
import com.moviemate.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Service
public class ShowService {

    private final ShowRepository showRepository;
    private final MovieRepository movieRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final BigDecimal convenienceFeePerSeat;
    private final int maxSeatsPerBooking;

    public ShowService(
            ShowRepository showRepository,
            MovieRepository movieRepository,
            ScreenRepository screenRepository,
            SeatRepository seatRepository,
            BookingSeatRepository bookingSeatRepository,
            @Value("${moviemate.booking.convenience-fee-per-seat:30.00}") BigDecimal convenienceFeePerSeat,
            @Value("${moviemate.booking.max-seats:10}") int maxSeatsPerBooking
    ) {
        this.showRepository = showRepository;
        this.movieRepository = movieRepository;
        this.screenRepository = screenRepository;
        this.seatRepository = seatRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.convenienceFeePerSeat = convenienceFeePerSeat;
        this.maxSeatsPerBooking = maxSeatsPerBooking;
    }

    @Transactional(readOnly = true)
    public MovieShowsResponse getMovieShows(Long movieId, String city, LocalDate showDate) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found."));

        LocalDate today = LocalDate.now();
        LocalTime nowTime = LocalTime.now();
        List<String> availableCities = showRepository.findAvailableCitiesForMovie(movieId, today);

        String selectedCity = (city != null && !city.isBlank()) ? city.trim()
                : (!availableCities.isEmpty() ? availableCities.getFirst() : null);

        List<LocalDate> availableDates = showRepository.findAvailableDatesForMovie(movieId, selectedCity, today);
        LocalDate selectedDate = (showDate != null) ? showDate
                : (!availableDates.isEmpty() ? availableDates.getFirst() : today);

        List<Show> shows = showRepository.findUpcomingShowsForMovie(
                movieId, selectedCity, selectedDate, today, nowTime
        );

        Map<Long, List<ShowSummaryResponse>> grouped = new LinkedHashMap<>();
        Map<Long, Theatre> theatreMap = new LinkedHashMap<>();
        for (Show show : shows) {
            Theatre t = show.getScreen().getTheatre();
            theatreMap.putIfAbsent(t.getId(), t);
            grouped.computeIfAbsent(t.getId(), k -> new ArrayList<>()).add(toSummary(show));
        }

        List<TheatreShowGroupResponse> groups = theatreMap.entrySet().stream()
                .map(entry -> {
                    Theatre t = entry.getValue();
                    return new TheatreShowGroupResponse(
                            t.getId(), t.getName(), t.getCity(), t.getAddress(), t.getAmenities(),
                            grouped.get(entry.getKey())
                    );
                })
                .toList();

        return new MovieShowsResponse(
                movie.getId(), movie.getTitle(), availableCities, availableDates,
                selectedCity, selectedDate, groups
        );
    }

    @Transactional(readOnly = true)
    public SeatLayoutResponse getSeatLayout(Long showId) {
        Show show = showRepository.findByIdWithDetails(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime not found."));

        Screen screen = show.getScreen();
        Movie movie = show.getMovie();
        List<Seat> seats = seatRepository.findByScreenIdOrderByRowLabelAscSeatNumberAsc(screen.getId());
        Set<Long> bookedSeatIds = bookingSeatRepository.findBookedSeatIdsByShowId(showId);

        List<SeatItemResponse> seatItems = seats.stream()
                .map(seat -> new SeatItemResponse(
                        seat.getId(),
                        seat.getRowLabel(),
                        seat.getSeatNumber(),
                        seat.getSeatCode(),
                        seat.getCategory(),
                        show.getPriceForCategory(seat.getCategory()),
                        bookedSeatIds.contains(seat.getId())
                ))
                .toList();

        int availableSeats = Math.max(0, screen.getTotalSeats() - bookedSeatIds.size());
        ShowSummaryResponse summary = new ShowSummaryResponse(
                show.getId(), movie.getId(), movie.getTitle(),
                screen.getTheatre().getId(), screen.getTheatre().getName(),
                screen.getTheatre().getCity(), screen.getTheatre().getAddress(),
                screen.getId(), screen.getName(), screen.getFormat(),
                show.getShowDate(), show.getStartTime(), show.getEndTime(),
                show.getRegularPrice(), show.getPremiumPrice(), show.getReclinerPrice(),
                screen.getTotalSeats(), availableSeats, show.getStatus()
        );

        return new SeatLayoutResponse(
                summary,
                movie.getPosterUrl(),
                movie.getCertification(),
                movie.getLanguage(),
                movie.getDurationMins(),
                convenienceFeePerSeat,
                maxSeatsPerBooking,
                screen.getTotalRows(),
                screen.getSeatsPerRow(),
                seatItems
        );
    }

    @Transactional(readOnly = true)
    public List<ShowSummaryResponse> getAllShowsForAdmin() {
        return showRepository.findAllWithDetails().stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional
    public ShowSummaryResponse createShow(ShowRequest req) {
        Movie movie = movieRepository.findById(req.movieId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found."));
        Screen screen = screenRepository.findById(req.screenId())
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found."));

        if (showRepository.existsByScreenIdAndShowDateAndStartTime(
                screen.getId(), req.showDate(), req.startTime())) {
            throw new ConflictException("A show is already scheduled on this screen at that date and time.");
        }

        validatePriceOrder(req.regularPrice(), req.premiumPrice(), req.reclinerPrice());

        Show show = new Show();
        show.setMovie(movie);
        show.setScreen(screen);
        show.setShowDate(req.showDate());
        show.setStartTime(req.startTime());
        show.setEndTime(req.startTime().plusMinutes(movie.getDurationMins() + 20L));
        show.setRegularPrice(req.regularPrice());
        show.setPremiumPrice(req.premiumPrice());
        show.setReclinerPrice(req.reclinerPrice());
        show.setStatus(ShowStatus.ACTIVE);

        return toSummary(showRepository.save(show));
    }

    @Transactional
    public ShowSummaryResponse updateShowPrices(Long showId, ShowPriceUpdateRequest req) {
        Show show = showRepository.findByIdWithDetails(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime not found."));
        validatePriceOrder(req.regularPrice(), req.premiumPrice(), req.reclinerPrice());
        show.setRegularPrice(req.regularPrice());
        show.setPremiumPrice(req.premiumPrice());
        show.setReclinerPrice(req.reclinerPrice());
        return toSummary(showRepository.save(show));
    }

    @Transactional
    public void deleteOrCancelShow(Long showId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime not found."));
        long activeBookings = bookingSeatRepository.countActiveBookedSeatsByShowId(showId);
        if (activeBookings > 0) {
            show.setStatus(ShowStatus.CANCELLED);
            showRepository.save(show);
        } else {
            showRepository.delete(show);
        }
    }

    private void validatePriceOrder(BigDecimal regular, BigDecimal premium, BigDecimal recliner) {
        if (premium.compareTo(regular) < 0 || recliner.compareTo(premium) < 0) {
            throw new BadRequestException("Seat prices must satisfy: Regular ≤ Premium ≤ Recliner.");
        }
    }

    private ShowSummaryResponse toSummary(Show show) {
        long booked = bookingSeatRepository.countActiveBookedSeatsByShowId(show.getId());
        int total = show.getScreen().getTotalSeats();
        return new ShowSummaryResponse(
                show.getId(),
                show.getMovie().getId(),
                show.getMovie().getTitle(),
                show.getScreen().getTheatre().getId(),
                show.getScreen().getTheatre().getName(),
                show.getScreen().getTheatre().getCity(),
                show.getScreen().getTheatre().getAddress(),
                show.getScreen().getId(),
                show.getScreen().getName(),
                show.getScreen().getFormat(),
                show.getShowDate(),
                show.getStartTime(),
                show.getEndTime(),
                show.getRegularPrice(),
                show.getPremiumPrice(),
                show.getReclinerPrice(),
                total,
                Math.max(0, total - (int) booked),
                show.getStatus()
        );
    }
}
