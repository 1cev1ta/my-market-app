package ru.yandex.practicum.mymarket.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.yandex.practicum.mymarket.service.CartAction;
import ru.yandex.practicum.mymarket.service.CartService;

@Controller
public class CartController {
    private final CartService carts;
    private final SessionCart sessionCart;

    public CartController(CartService carts, SessionCart sessionCart) {
        this.carts = carts;
        this.sessionCart = sessionCart;
    }

    @GetMapping({"/cart", "/cart/items"})
    public String cart(HttpSession session, Model model) {
        var cart = carts.get(sessionCart.id(session));
        model.addAttribute("items", cart.items());
        model.addAttribute("total", cart.total());
        return "cart";
    }

    @PostMapping("/cart/items")
    public String change(@RequestParam long id, @RequestParam CartAction action,
                          HttpSession session, Model model) {
        carts.change(sessionCart.id(session), id, action);
        return cart(session, model);
    }
}
