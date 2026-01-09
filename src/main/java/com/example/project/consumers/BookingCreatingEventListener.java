package com.example.project.consumers;


import com.example.project.entity.Tour;
import com.example.project.event.TourBookingCreatingEvent;
import com.example.project.event.TourBookingCreatingResponseEvent;
import com.example.project.exceptions.TourNotFoundException;
import com.example.project.repository.TourRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingCreatingEventListener {
    private final TourRepository tourRepository;

    @RabbitListener(queues = "home.travel.agency.queue")
    @SendTo
    public TourBookingCreatingResponseEvent handleBookingCreatingEvent(
            TourBookingCreatingEvent event) {

        log.info("📥 Tour Service получил запрос: {}", event);

        Tour tour = tourRepository.findById(event.getTourId()).orElse(null);

        TourBookingCreatingResponseEvent response = new TourBookingCreatingResponseEvent();
        response.setTourId(event.getTourId());
        response.setCorrelationId(event.getCorrelationId());

        if (tour == null) {
            response.setExists(false);
            return response;
        }

        response.setName(tour.getName());
        response.setTourType(tour.getTourType());
        response.setTransferType(tour.getTransferType());
        response.setHotelType(tour.getHotelType());
        response.setPrice(tour.getPrice());
        response.setExists(true);

        log.info("📤 Tour Service отправляет ответ: {}", response);
        return response;
    }
}

