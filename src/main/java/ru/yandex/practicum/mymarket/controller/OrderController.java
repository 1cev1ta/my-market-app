package ru.yandex.practicum.mymarket.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
    public String orders(HttpSession session, Model model) {
        model.addAttribute("orders", orders.list(sessionCart.id(session)));
        return "orders";
    }

    @GetMapping("/orders/{id}")
    public String order(@PathVariable long id, @RequestParam(defaultValue = "false") boolean newOrder,
                         HttpSession session, Model model) {
        model.addAttribute("order", orders.get(sessionCart.id(session), id));
        model.addAttribute("newOrder", newOrder);
        return "order";
    }

    @PostMapping("/buy")
    public String buy(HttpSession session) {
        return "redirect:/orders/" + orders.buy(sessionCart.id(session)) + "?newOrder=true";
    }
}
