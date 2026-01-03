package com.example.project.controller;

import com.example.project.dto.ContactDto;
import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.interfaces.TourService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequiredArgsConstructor
@Slf4j
public class MainController {

    private final TourService tourService;

    @GetMapping("/main")
    public String home(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size,
            @RequestParam(defaultValue = "hot") String sort,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String transferType,
            @RequestParam(required = false) String hotelType,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String search,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith,
            Model model
    ) {
        log.info("Запрос на главную страницу: page={}, size={}, sort={}", page, size, sort);
        log.info("Фильтры: type={}, transferType={}, hotelType={}, minPrice={}, maxPrice={}, search={}",
                type, transferType, hotelType, minPrice, maxPrice, search);

        FilterDto filterDto = FilterDto.builder()
                .type(type)
                .transferType(transferType)
                .hotelType(hotelType)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .search(search)
                .build();

        model.addAttribute("filterDto", filterDto);

        try {
            Page<TourDto> toursPage = tourService.searchTours(
                    type, transferType, hotelType,
                    minPrice, maxPrice, search,
                    sort, page, size
            );

            log.info("Найдено туров: {}, всего страниц: {}",
                    toursPage.getTotalElements(), toursPage.getTotalPages());

            log.info("toursPage.isEmpty(): {}", toursPage.isEmpty());
            log.info("toursPage.getContent().size(): {}", toursPage.getContent().size());
            if (!toursPage.isEmpty()) {
                log.info("Первый тур: {}", toursPage.getContent().get(0));
            }
            log.info("Все туры в странице:");
            toursPage.getContent().forEach(tour -> log.info("  - Tour: id={}, name={}, price={}",
                    tour.getId(), tour.getName(), tour.getPrice()));

            model.addAttribute("toursPage", toursPage);
            model.addAttribute("filterDto", filterDto);
            model.addAttribute("currentPage", page);
            model.addAttribute("totalPages", toursPage.getTotalPages());
            model.addAttribute("currentSort", sort);

            if ("XMLHttpRequest".equals(requestedWith)) {
                return "home/main :: toursContent";
            }

        } catch (Exception e) {
            log.error("Ошибка при загрузке туров", e);
            model.addAttribute("error", "Не удалось загрузить туры. Попробуйте позже.");
            model.addAttribute("toursPage", Page.empty());
            model.addAttribute("currentPage", 0);
            model.addAttribute("totalPages", 0);
            model.addAttribute("currentSort", sort);
        }

        return "home/main";
    }

    @GetMapping("/about")
    public String about() {
        return "home/about";
    }

    @GetMapping("/contact")
    public String contact(Model model) {
        model.addAttribute("contactDto", new ContactDto());
        return "home/contact";
    }

    @PostMapping("/contact")
    public String submitContact(@Valid @ModelAttribute ContactDto contactDto,
                                BindingResult result,
                                RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "home/contact";
        }

        try {
            redirectAttributes.addFlashAttribute("success", "Сообщение успешно отправлено!");
        } catch (Exception e) {
            log.error("Ошибка при отправке сообщения", e);
            redirectAttributes.addFlashAttribute("error", "Не удалось отправить сообщение.");
        }

        return "redirect:/contact";
    }

    @GetMapping("/api/tours/test-filters")
    @ResponseBody
    public Page<TourDto> testFilters(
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
        return tourService.searchTours(type, transferType, hotelType,
                minPrice, maxPrice, search, sort, page, size);
    }
}