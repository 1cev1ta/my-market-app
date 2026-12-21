package ru.yandex.practicum.mymarket.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebSession;
import reactor.core.publisher.Mono;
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
    public Mono<String> cart(WebSession session, Model model) {
        return sessionCart.id(session).flatMap(carts::get).map(cart -> {
            model.addAttribute("items", cart.items());
            model.addAttribute("total", cart.total());
            return "cart";
        });
    }

    @PostMapping("/cart/items")
    public Mono<String> change(ServerWebExchange exchange, WebSession session) {
        return FormParameters.read(exchange).flatMap(form -> {
            long id = form.id();
            CartAction action = CartAction.valueOf(form.required("action"));
            return sessionCart.id(session).flatMap(cartId -> carts.change(cartId, id, action))
                    .thenReturn("redirect:/cart/items");
        });
    }
}
