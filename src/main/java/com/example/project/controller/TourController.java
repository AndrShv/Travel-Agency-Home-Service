package com.example.project.controller;

import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.interfaces.TourService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/tours")
@RequiredArgsConstructor
public class TourController {

    private final TourService tourService;

    @GetMapping
    public String catalog(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "isHot") String sort,
            @ModelAttribute FilterDto filterDto,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith,
            Model model
    ) {
        Page<TourDto> toursPage = tourService.getFilteredTours(page, size, sort, filterDto);

        model.addAttribute("tours", toursPage.getContent());
        model.addAttribute("toursPage", toursPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", toursPage.getTotalPages());
        model.addAttribute("size", size);
        model.addAttribute("sort", sort);
        model.addAttribute("filterDto", filterDto);
        model.addAttribute("departureCities", tourService.getAllDepartureCities());
        model.addAttribute("arrivalCities", tourService.getAllArrivalCities());

        if ("XMLHttpRequest".equals(requestedWith)) {
            return "home/catalog :: toursContent";
        }

        return "home/catalog";
    }

    @ModelAttribute
    public FilterDto filterDto(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String transferType,
            @RequestParam(required = false) String hotelType,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String departureCity,
            @RequestParam(required = false) String arrivalCity
    ) {
        return FilterDto.builder()
                .type(type)
                .transferType(transferType)
                .hotelType(hotelType)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .search(search)
                .departureCity(departureCity)
                .arrivalCity(arrivalCity)
                .build();
    }
}