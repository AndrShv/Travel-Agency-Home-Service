package com.example.project.controller;



import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.interfaces.TourService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
// Добавлен импорт для работы с HttpServletRequest
import jakarta.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/tours")
@RequiredArgsConstructor
public class TourController {

    private final TourService tourService;


    @GetMapping
    public String tourCatalog(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "isHot") String sort,
            @ModelAttribute("filterDto") FilterDto filterDto,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith,
            Model model,
            HttpServletRequest request) {
        if (filterDto == null) {
            filterDto = new FilterDto();
        }
        System.out.println("=== ПАРАМЕТРЫ ФИЛЬТРАЦИИ ===");
        System.out.println("departureCity: [" + filterDto.getDepartureCity() + "]");
        System.out.println("arrivalCity: [" + filterDto.getArrivalCity() + "]");

        Page<TourDto> toursPage = tourService.getFilteredTours(page, size, sort, filterDto);

        System.out.println("Найдено туров: " + toursPage.getTotalElements());

        List<String> departureCities = tourService.getAllDepartureCities();
        List<String> arrivalCities = tourService.getAllArrivalCities();

        model.addAttribute("tours", toursPage.getContent());
        model.addAttribute("currentPage", toursPage.getNumber());
        model.addAttribute("totalPages", toursPage.getTotalPages());
        model.addAttribute("totalElements", toursPage.getTotalElements());
        model.addAttribute("size", size);
        model.addAttribute("toursPage", toursPage);
        model.addAttribute("filterDto", filterDto);
        model.addAttribute("hasNext", toursPage.hasNext());
        model.addAttribute("hasPrevious", toursPage.hasPrevious());
        model.addAttribute("sort", sort);
        model.addAttribute("departureCities", departureCities);
        model.addAttribute("arrivalCities", arrivalCities);

        Object csrfToken = request.getAttribute("_csrf");
        if (csrfToken != null) {
            model.addAttribute("_csrf", csrfToken);
        }

        boolean isAjax = "XMLHttpRequest".equals(requestedWith);

        if (isAjax) {
            return "home/catalog :: toursContent";
        }
        return "home/catalog";
    }


    private Sort getSort(String sort) {
        return switch (sort) {
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            case "name_asc" -> Sort.by("name").ascending();
            case "name_desc" -> Sort.by("name").descending();
            default -> Sort.by("popularity").descending();
        };
    }

    @ModelAttribute("filterDto")
    public FilterDto initFilterDto(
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
