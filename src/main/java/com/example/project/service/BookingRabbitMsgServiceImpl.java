package com.example.project.service;


import com.example.project.event.TourBookingEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Getter
@Setter
public class BookingRabbitMsgServiceImpl {

    private final TopicExchange bookingExchange;
    private final RabbitTemplate rabbitTemplate;

    public void sendBookingMessage(TourBookingEvent event) {
        String routingKey = "booking.#";
        rabbitTemplate.convertAndSend(bookingExchange.getName(), routingKey, event);

    }
}
