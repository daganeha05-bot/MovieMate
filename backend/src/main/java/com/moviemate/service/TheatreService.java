package com.moviemate.service;

import com.moviemate.dto.TheatreDtos.*;
import com.moviemate.entity.Screen;
import com.moviemate.entity.Seat;
import com.moviemate.entity.Theatre;
import com.moviemate.entity.enums.SeatCategory;
import com.moviemate.exception.ConflictException;
import com.moviemate.exception.ResourceNotFoundException;
import com.moviemate.repository.ScreenRepository;
import com.moviemate.repository.SeatRepository;
import com.moviemate.repository.TheatreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TheatreService {

    private final TheatreRepository theatreRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;

    public TheatreService(
            TheatreRepository theatreRepository,
            ScreenRepository screenRepository,
            SeatRepository seatRepository
    ) {
        this.theatreRepository = theatreRepository;
        this.screenRepository = screenRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<String> getCities() {
        return theatreRepository.findDistinctCities();
    }

    @Transactional(readOnly = true)
    public List<TheatreResponse> listTheatres(String city) {
        List<Theatre> theatres = (city == null || city.isBlank())
                ? theatreRepository.findAllByOrderByCityAscNameAsc()
                : theatreRepository.findByCityIgnoreCaseOrderByNameAsc(city.trim());

        return theatres.stream()
                .map(t -> {
                    List<ScreenResponse> screens = screenRepository.findByTheatreIdOrderByNameAsc(t.getId())
                            .stream()
                            .map(ScreenResponse::from)
                            .toList();
                    return TheatreResponse.from(t, screens);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ScreenResponse> listAllScreens() {
        return screenRepository.findAllWithTheatre().stream()
                .map(ScreenResponse::from)
                .toList();
    }

    @Transactional
    public TheatreResponse createTheatre(TheatreRequest req) {
        Theatre theatre = new Theatre();
        theatre.setName(req.name().trim());
        theatre.setCity(req.city().trim());
        theatre.setAddress(req.address().trim());
        theatre.setAmenities(req.amenities() != null && !req.amenities().isBlank() ? req.amenities().trim() : null);
        Theatre saved = theatreRepository.save(theatre);
        return TheatreResponse.from(saved, List.of());
    }

    @Transactional
    public void deleteTheatre(Long id) {
        Theatre theatre = theatreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found."));
        theatreRepository.delete(theatre);
    }

    @Transactional
    public ScreenResponse createScreenWithSeats(ScreenRequest req) {
        Theatre theatre = theatreRepository.findById(req.theatreId())
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found."));

        if (screenRepository.findByTheatreIdAndNameIgnoreCase(theatre.getId(), req.name().trim()).isPresent()) {
            throw new ConflictException("A screen with this name already exists at " + theatre.getName() + ".");
        }

        Screen screen = new Screen();
        screen.setTheatre(theatre);
        screen.setName(req.name().trim());
        screen.setFormat(req.format().trim());
        screen.setTotalRows(req.totalRows());
        screen.setSeatsPerRow(req.seatsPerRow());
        screen.setTotalSeats(req.totalRows() * req.seatsPerRow());
        Screen savedScreen = screenRepository.save(screen);

        generateSeatsForScreen(savedScreen);
        return ScreenResponse.from(savedScreen);
    }

    /**
     * Generates a balanced cinema seating layout:
     *   - Front ~40% rows: REGULAR
     *   - Middle ~40% rows: PREMIUM
     *   - Back ~20% rows (at least 1 row): RECLINER
     */
    @Transactional
    public void generateSeatsForScreen(Screen screen) {
        if (seatRepository.countByScreenId(screen.getId()) > 0) {
            return;
        }
        int rows = screen.getTotalRows();
        int cols = screen.getSeatsPerRow();
        int regularEnd = Math.max(1, (int) Math.floor(rows * 0.4));
        int reclinerRows = Math.max(1, rows >= 8 ? 2 : 1);
        int reclinerStart = rows - reclinerRows;

        List<Seat> seats = new ArrayList<>(rows * cols);
        for (int r = 0; r < rows; r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            SeatCategory category;
            if (r < regularEnd) {
                category = SeatCategory.REGULAR;
            } else if (r >= reclinerStart) {
                category = SeatCategory.RECLINER;
            } else {
                category = SeatCategory.PREMIUM;
            }
            for (int c = 1; c <= cols; c++) {
                Seat seat = new Seat();
                seat.setScreen(screen);
                seat.setRowLabel(rowLabel);
                seat.setSeatNumber(c);
                seat.setSeatCode(rowLabel + c);
                seat.setCategory(category);
                seats.add(seat);
            }
        }
        seatRepository.saveAll(seats);
    }
}
