package com.example.project.entity;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TourCacheModel {

    private UUID id;
    private String name;
    private String description;
    private String departureCity;
    private String arrivalCity;
    private String departureDate;
    private String returnDate;
    private String tourType;
    private String transferType;
    private String hotelType;
    private BigDecimal price;
    private String imageUrl;
    private boolean newTour;
    private boolean hotTour;

}

