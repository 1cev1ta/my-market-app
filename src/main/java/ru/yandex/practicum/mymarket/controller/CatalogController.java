package ru.yandex.practicum.mymarket.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebSession;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.service.CartAction;
import ru.yandex.practicum.mymarket.service.CartService;
import ru.yandex.practicum.mymarket.service.CatalogService;
import ru.yandex.practicum.mymarket.service.SortMode;

@Controller
public class CatalogController {
    private final CatalogService catalog;
    private final CartService carts;
    private final SessionCart sessionCart;

    public CatalogController(CatalogService catalog, CartService carts, SessionCart sessionCart) {
        this.catalog = catalog;
        this.carts = carts;
        this.sessionCart = sessionCart;
    }

    @GetMapping({"/", "/items"})
    public Mono<String> items(@RequestParam(defaultValue = "") String search,
                              @RequestParam(defaultValue = "NO") SortMode sort,
                              @RequestParam(defaultValue = "1") int pageNumber,
                              @RequestParam(defaultValue = "5") int pageSize,
                              WebSession session, Model model) {
        return sessionCart.id(session).flatMap(id -> catalog.find(id, search, sort, pageNumber, pageSize))
                .map(page -> {
                    model.addAttribute("items", page.items());
                    model.addAttribute("paging", page.paging());
                    model.addAttribute("search", search);
                    model.addAttribute("sort", sort.name());
                    return "items";
                });
    }

    @PostMapping("/items")
    public Mono<String> changeFromCatalog(ServerWebExchange exchange, WebSession session) {
        return FormParameters.read(exchange).flatMap(form -> {
            String search = form.value("search", "");
            SortMode sort = SortMode.valueOf(form.value("sort", "NO"));
            int number = Integer.parseInt(form.value("pageNumber", "1"));
            int size = Integer.parseInt(form.value("pageSize", "5"));
            catalog.validatePage(search, number, size);
            CartAction action = catalogAction(form.required("action"));
            long productId = form.id();
            String redirect = UriComponentsBuilder.fromPath("/items")
                    .queryParam("search", "{search}").queryParam("sort", sort.name())
                    .queryParam("pageNumber", number).queryParam("pageSize", size)
                    .encode().buildAndExpand(search).toUriString();
            return sessionCart.id(session).flatMap(id -> carts.change(id, productId, action))
                    .thenReturn("redirect:" + redirect);
        });
    }

    @GetMapping("/items/{id}")
    public Mono<String> item(@PathVariable long id, WebSession session, Model model) {
        return sessionCart.id(session).flatMap(cartId -> catalog.get(cartId, id)).map(item -> {
            model.addAttribute("item", item);
            return "item";
        });
    }

    @PostMapping("/items/{id}")
    public Mono<String> changeItem(@PathVariable long id, ServerWebExchange exchange, WebSession session) {
        return FormParameters.read(exchange).flatMap(form -> {
            CartAction action = catalogAction(form.required("action"));
            return sessionCart.id(session).flatMap(cartId -> carts.change(cartId, id, action))
                    .thenReturn("redirect:/items/" + id);
        });
    }

    private CartAction catalogAction(String value) {
        CartAction action = CartAction.valueOf(value);
        if (action == CartAction.DELETE) {
            throw new IllegalArgumentException("Для удаления используйте страницу корзины");
        }
        return action;
    }
}
