package com.example.project.event;


import com.example.project.entity.TourCacheModel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TourBookingEvent {

    private TourCacheModel tour;
    private String actionType;
    private String username;
    private UUID userId;
    private String email;

}

