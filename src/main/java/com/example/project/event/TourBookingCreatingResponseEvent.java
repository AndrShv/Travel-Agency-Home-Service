package com.example.project.event;

import com.example.project.enums.HotelType;
import com.example.project.enums.TourType;
import com.example.project.enums.TransferType;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class TourBookingCreatingResponseEvent {
    private UUID tourId;
    private String correlationId;
    private String name;
    private TourType tourType;
    private TransferType transferType;
    private HotelType hotelType;
    private BigDecimal price;
    private boolean exists;


}

