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


@Controller
@RequestMapping("/tours")
@RequiredArgsConstructor
public class TourController {

    private final TourService tourService;

    @GetMapping
    public String catalog(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "hot") String sort,
            @ModelAttribute FilterDto filterDto,
            Model model
    ) {
        Page<TourDto> toursPage = tourService.getFilteredTours(page, size, sort, filterDto);

        model.addAttribute("tours", toursPage.getContent());
        model.addAttribute("toursPage", toursPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", toursPage.getTotalPages());
        model.addAttribute("sort", sort);
        model.addAttribute("filterDto", filterDto);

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

