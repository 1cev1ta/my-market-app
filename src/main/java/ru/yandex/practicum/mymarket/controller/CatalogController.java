package ru.yandex.practicum.mymarket.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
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
    public String items(@RequestParam(defaultValue = "") String search,
                        @RequestParam(defaultValue = "NO") SortMode sort,
                        @RequestParam(defaultValue = "1") int pageNumber,
                        @RequestParam(defaultValue = "5") int pageSize,
                        HttpSession session, Model model) {
        var page = catalog.find(sessionCart.id(session), search, sort, pageNumber, pageSize);
        model.addAttribute("items", page.items());
        model.addAttribute("paging", page.paging());
        model.addAttribute("search", search);
        model.addAttribute("sort", sort.name());
        return "items";
    }

    @PostMapping("/items")
    public String changeFromCatalog(@RequestParam long id, @RequestParam CartAction action,
                                    @RequestParam(defaultValue = "") String search,
                                    @RequestParam(defaultValue = "NO") SortMode sort,
                                    @RequestParam(defaultValue = "1") int pageNumber,
                                    @RequestParam(defaultValue = "5") int pageSize,
                                    HttpSession session, RedirectAttributes redirect) {
        catalog.find(sessionCart.id(session), search, sort, pageNumber, pageSize);
        requireCatalogAction(action);
        carts.change(sessionCart.id(session), id, action);
        redirect.addAttribute("search", search);
        redirect.addAttribute("sort", sort.name());
        redirect.addAttribute("pageNumber", pageNumber);
        redirect.addAttribute("pageSize", pageSize);
        return "redirect:/items";
    }

    @GetMapping("/items/{id}")
    public String item(@PathVariable long id, HttpSession session, Model model) {
        model.addAttribute("item", catalog.get(sessionCart.id(session), id));
        return "item";
    }

    @PostMapping("/items/{id}")
    public String changeItem(@PathVariable long id, @RequestParam CartAction action,
                             HttpSession session, Model model) {
        requireCatalogAction(action);
        carts.change(sessionCart.id(session), id, action);
        return item(id, session, model);
    }

    private void requireCatalogAction(CartAction action) {
        if (action == CartAction.DELETE) {
            throw new IllegalArgumentException("Для удаления используйте страницу корзины");
        }
    }
}
