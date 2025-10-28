package com.example.project.rest;

import com.example.project.dto.TourDto;
import com.example.project.interfaces.TourService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tours")
public class TourRestController {

    private final TourService tourService;

    @GetMapping
    public List<TourDto> getAllTours() {
        return tourService.getAllTours();
    }

    @GetMapping("/{id}")
    public TourDto getTourById(@PathVariable UUID id) {
        return tourService.getTourById(id);
    }

    @PostMapping("/create")
    public ResponseEntity<TourDto> createTour(@RequestBody TourDto dto) {
        return ResponseEntity.ok(tourService.createTour(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TourDto> updateTour(@PathVariable UUID id, @RequestBody TourDto dto) {
        return ResponseEntity.ok(tourService.updateTour(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTour(@PathVariable UUID id) {
        tourService.deleteTour(id);
        return ResponseEntity.noContent().build();
    }

}

