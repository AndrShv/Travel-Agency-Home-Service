package com.example.project.rest;

import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.interfaces.TourService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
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
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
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

    @GetMapping("/hot")
    public List<TourDto> getHotTours() {
        return tourService.getHotTours();
    }

    @GetMapping("/search")
    public Page<TourDto> searchTours(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String transferType,
            @RequestParam(required = false) String hotelType,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "hot") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return tourService.searchTours(type, transferType, hotelType, minPrice, maxPrice, search, sort, page, size);
    }

    @PostMapping("/filter")
    public Page<TourDto> getFilteredTours(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "hot") String sort,
            @RequestBody FilterDto filterDto
    ) {
        return tourService.getFilteredTours(page, size, sort, filterDto);
    }

    @GetMapping("/departure-cities")
    public List<String> getAllDepartureCities() {
        return tourService.getAllDepartureCities();
    }

    @GetMapping("/arrival-cities")
    public List<String> getAllArrivalCities() {
        return tourService.getAllArrivalCities();
    }
}
