package com.example.project.consumers;

import com.example.project.event.AuthEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthEventListener {


    @SendTo
    @RabbitListener(queues = "auth.travel.agency.queue")
    public AuthEvent handleUserRegistered(AuthEvent event) {
        System.out.println("Пользователь " + event.getEmail() +
                " создал тур " + event.getTourName());
        return event;
    }
}

