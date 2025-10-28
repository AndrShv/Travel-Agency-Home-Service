package com.example.project.dto;



import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TourDto {
    private UUID id;

    @NotNull(message = "Tour name cannot be null")
    private String name;

    @NotNull(message = "Description cannot be null")
    private String description;
    private String departureCity;
    private String arrivalCity;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String departureDate;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private String returnDate;
    private String tourType;
    private String transferType;
    private String hotelType;
    private BigDecimal price;
    private String imageUrl;
    @JsonProperty("isNew")
    private boolean newTour;
    @JsonProperty("isHot")
    private boolean hotTour;

}
