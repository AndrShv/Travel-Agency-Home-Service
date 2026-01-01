package com.example.project.consumers;

import com.example.project.enums.UserActionType;
import com.example.project.event.AuthEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
public class AuthEventListener {

    @RabbitListener(queues = "auth.travel.agency.queue")
    public void handleAuthEvent(AuthEvent event) {
        UserActionType action = event.getActionType();

        switch (action) {
            case CREATED -> System.out.println("🟢 Пользователь " + event.getUsername()
                    + " (" + event.getEmail() + ") создал тур: " + event.getTourName());
            case UPDATED -> System.out.println("🟡 Пользователь " + event.getUsername()
                    + " (" + event.getEmail() + ") обновил тур: " + event.getTourName());
            case DELETED -> System.out.println("🔴 Пользователь " + event.getUsername()
                    + " (" + event.getEmail() + ") удалил тур: " + event.getTourName());
            case GETBYID -> System.out.println("🔵 Пользователь " + event.getUsername()
                    + " (" + event.getEmail() + ") получил тур по ID: " + event.getTourName());
            default -> System.out.println("⚪ Другое действие: " + action);
        }
    }
}


