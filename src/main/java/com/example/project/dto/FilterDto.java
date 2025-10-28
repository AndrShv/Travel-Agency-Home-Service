package com.example.project.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FilterDto {

    private String type;
    private String transferType;
    private String hotelType;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private String search;
    private String departureCity;
    private String arrivalCity;

    public boolean hasFilters() {
        return (type != null && !type.isBlank()) ||
                (transferType != null && !transferType.isBlank()) ||
                (hotelType != null && !hotelType.isBlank()) ||
                (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) > 0) ||
                (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) > 0) ||
                (search != null && !search.isBlank()) ||
                (departureCity != null && !departureCity.isBlank()) ||
                (arrivalCity != null && !arrivalCity.isBlank());
    }

    public int getActiveFiltersCount() {
        int count = 0;
        if (type != null && !type.isBlank()) count++;
        if (transferType != null && !transferType.isBlank()) count++;
        if (hotelType != null && !hotelType.isBlank()) count++;
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) > 0) count++;
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) > 0) count++;
        if (search != null && !search.isBlank()) count++;
        if (departureCity != null && !departureCity.isBlank()) count++;
        if (arrivalCity != null && !arrivalCity.isBlank()) count++;
        return count;
    }
}


