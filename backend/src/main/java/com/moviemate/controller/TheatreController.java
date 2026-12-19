package com.moviemate.controller;

import com.moviemate.dto.TheatreDtos.TheatreResponse;
import com.moviemate.service.TheatreService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/theatres")
public class TheatreController {

    private final TheatreService theatreService;

    public TheatreController(TheatreService theatreService) {
        this.theatreService = theatreService;
    }

    @GetMapping
    public ResponseEntity<List<TheatreResponse>> listTheatres(@RequestParam(required = false) String city) {
        return ResponseEntity.ok(theatreService.listTheatres(city));
    }

    @GetMapping("/cities")
    public ResponseEntity<List<String>> listCities() {
        return ResponseEntity.ok(theatreService.getCities());
    }
}
