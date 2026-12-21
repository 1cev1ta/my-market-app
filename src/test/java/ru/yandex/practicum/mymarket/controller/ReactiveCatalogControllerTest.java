package ru.yandex.practicum.mymarket.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.dto.CatalogPage;
import ru.yandex.practicum.mymarket.dto.Paging;
import ru.yandex.practicum.mymarket.service.CartAction;
import ru.yandex.practicum.mymarket.service.CartService;
import ru.yandex.practicum.mymarket.service.CatalogService;
import ru.yandex.practicum.mymarket.service.SortMode;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(CatalogController.class)
class ReactiveCatalogControllerTest {
    @Autowired
    private WebTestClient client;
    @MockitoBean
    private CatalogService catalog;
    @MockitoBean
    private CartService carts;
    @MockitoBean
    private SessionCart sessionCart;

    @Test
    void usesDefaultCatalogParameters() {
        when(sessionCart.id(any())).thenReturn(Mono.just("cart"));
        when(catalog.find("cart", "", SortMode.NO, 1, 5))
                .thenReturn(Mono.just(new CatalogPage(List.of(), new Paging(5, 1, false, false))));
        client.get().uri("/items").exchange().expectStatus().isOk();
        verify(catalog).find("cart", "", SortMode.NO, 1, 5);
    }

    @Test
    void composesCartMutationBeforeRedirect() {
        when(sessionCart.id(any())).thenReturn(Mono.just("cart"));
        when(carts.change("cart", 1, CartAction.PLUS)).thenReturn(Mono.empty());
        client.post().uri("/items/1").body(BodyInserters.fromFormData("action", "PLUS"))
                .exchange().expectStatus().is3xxRedirection().expectHeader().location("/items/1");
        verify(carts).change("cart", 1, CartAction.PLUS);
    }
}
