package ru.yandex.practicum.mymarket.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.mymarket.dto.CatalogPage;
import ru.yandex.practicum.mymarket.dto.Paging;
import ru.yandex.practicum.mymarket.service.CartAction;
import ru.yandex.practicum.mymarket.service.CartService;
import ru.yandex.practicum.mymarket.service.CatalogService;
import ru.yandex.practicum.mymarket.service.SortMode;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

@WebMvcTest(CatalogController.class)
class CatalogControllerTest {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CatalogService catalog;
    @MockitoBean
    private CartService carts;
    @MockitoBean
    private SessionCart sessionCart;

    @Test
    void passesDefaultCatalogParametersToService() throws Exception {
        when(sessionCart.id(any())).thenReturn("cart");
        when(catalog.find("cart", "", SortMode.NO, 1, 5)).thenReturn(
                new CatalogPage(List.of(), new Paging(5, 1, false, false)));

        mvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(view().name("items"))
                .andExpect(model().attribute("sort", "NO"));

        verify(catalog).find("cart", "", SortMode.NO, 1, 5);
        verifyNoInteractions(carts);
    }

    @Test
    void changesItemAndRedirectsToGet() throws Exception {
        when(sessionCart.id(any())).thenReturn("cart");

        mvc.perform(post("/items/1").param("action", "PLUS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items/1"));

        verify(carts).change("cart", 1, CartAction.PLUS);
        verifyNoMoreInteractions(carts);
        verifyNoInteractions(catalog);
    }
}
