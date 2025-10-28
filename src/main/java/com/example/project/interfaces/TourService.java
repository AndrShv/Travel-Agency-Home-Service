package com.example.project.interfaces;




import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.entity.Tour;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface TourService {

    List<TourDto> getAllTours();

    TourDto getTourById(UUID id);

    TourDto createTour(TourDto tourDto);

    TourDto updateTour(UUID id, TourDto tourDto);

    void deleteTour(UUID id);
    List<TourDto> getHotTours();

    Page<TourDto> getFilteredTours(int page, int size, String sort, FilterDto filterDto);



    Page<TourDto> searchTours(String type,
                              String transferType,
                              String hotelType,
                              BigDecimal minPrice,
                              BigDecimal maxPrice,
                              String search,
                              String sort,
                              int page,
                              int size);

    void updateTour(Tour updatedTour);
    List<String> getAllDepartureCities();
    List<String> getAllArrivalCities();
}


