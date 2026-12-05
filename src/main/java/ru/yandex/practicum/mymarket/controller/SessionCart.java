package ru.yandex.practicum.mymarket.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;
import ru.yandex.practicum.mymarket.service.CartService;

@Component
public class SessionCart {
    private static final String ATTRIBUTE = SessionCart.class.getName();
    private final CartService carts;

    public SessionCart(CartService carts) {
        this.carts = carts;
    }

    public String id(HttpSession session) {
        synchronized (WebUtils.getSessionMutex(session)) {
            String id = (String) session.getAttribute(ATTRIBUTE);
            if (id == null) {
                id = carts.create();
                session.setAttribute(ATTRIBUTE, id);
            }
            return id;
        }
    }
}
