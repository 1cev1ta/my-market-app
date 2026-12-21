package ru.yandex.practicum.mymarket.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.WebSession;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.service.OrderService;

@Controller
public class OrderController {
    private final OrderService orders;
    private final SessionCart sessionCart;

    public OrderController(OrderService orders, SessionCart sessionCart) {
        this.orders = orders;
        this.sessionCart = sessionCart;
    }

    @GetMapping("/orders")
    public Mono<String> orders(WebSession session, Model model) {
        return sessionCart.id(session).flatMap(orders::list).map(found -> {
            model.addAttribute("orders", found);
            return "orders";
        });
    }

    @GetMapping("/orders/{id}")
    public Mono<String> order(@PathVariable long id, @RequestParam(defaultValue = "false") boolean newOrder,
                              WebSession session, Model model) {
        return sessionCart.id(session).flatMap(cartId -> orders.get(cartId, id)).map(order -> {
            model.addAttribute("order", order);
            model.addAttribute("newOrder", newOrder);
            return "order";
        });
    }

    @PostMapping("/buy")
    public Mono<String> buy(WebSession session) {
        return sessionCart.id(session).flatMap(orders::buy)
                .map(id -> "redirect:/orders/" + id + "?newOrder=true");
    }
}
