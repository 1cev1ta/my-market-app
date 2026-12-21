package ru.yandex.practicum.mymarket.controller;

import org.springframework.stereotype.Component;
import org.springframework.web.server.WebSession;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.service.CartService;

import java.util.UUID;

@Component
public class SessionCart {
    private static final String ATTRIBUTE = SessionCart.class.getName();
    private final CartService carts;

    public SessionCart(CartService carts) {
        this.carts = carts;
    }

    public Mono<String> id(WebSession session) {
        return Mono.defer(() -> {
            session.start();
            String id = (String) session.getAttributes().computeIfAbsent(ATTRIBUTE,
                    key -> UUID.randomUUID().toString());
            return carts.ensureExists(id);
        });
    }
}
