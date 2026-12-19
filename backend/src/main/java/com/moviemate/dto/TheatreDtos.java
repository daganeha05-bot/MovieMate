package com.moviemate.dto;

import com.moviemate.entity.Screen;
import com.moviemate.entity.Theatre;
import jakarta.validation.constraints.*;
import java.util.List;

public final class TheatreDtos {
    private TheatreDtos() {}

    public record TheatreRequest(
            @NotBlank(message = "Theatre name is required.")
            @Size(max = 150)
            String name,

            @NotBlank(message = "City is required.")
            @Size(max = 80)
            String city,

            @NotBlank(message = "Address is required.")
            @Size(max = 300)
            String address,

            @Size(max = 255)
            String amenities
    ) {}

    public record ScreenRequest(
            @NotNull(message = "Theatre ID is required.")
            Long theatreId,

            @NotBlank(message = "Screen name is required.")
            @Size(max = 80)
            String name,

            @NotBlank(message = "Format is required.")
            @Size(max = 40)
            String format,

            @NotNull @Min(4) @Max(12)
            Integer totalRows,

            @NotNull @Min(6) @Max(14)
            Integer seatsPerRow
    ) {}

    public record ScreenResponse(
            Long id,
            Long theatreId,
            String theatreName,
            String city,
            String name,
            String format,
            Integer totalRows,
            Integer seatsPerRow,
            Integer totalSeats
    ) {
        public static ScreenResponse from(Screen s) {
            return new ScreenResponse(
                    s.getId(),
                    s.getTheatre().getId(),
                    s.getTheatre().getName(),
                    s.getTheatre().getCity(),
                    s.getName(),
                    s.getFormat(),
                    s.getTotalRows(),
                    s.getSeatsPerRow(),
                    s.getTotalSeats()
            );
        }
    }

    public record TheatreResponse(
            Long id,
            String name,
            String city,
            String address,
            String amenities,
            List<ScreenResponse> screens
    ) {
        public static TheatreResponse from(Theatre t, List<ScreenResponse> screens) {
            return new TheatreResponse(
                    t.getId(), t.getName(), t.getCity(), t.getAddress(), t.getAmenities(), screens
            );
        }
    }
}
