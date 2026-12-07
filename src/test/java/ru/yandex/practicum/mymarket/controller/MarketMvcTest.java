package ru.yandex.practicum.mymarket.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.repository.ProductRepository;


import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Sql("/clean.sql")
class MarketMvcTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ProductRepository products;
    private Product product;

    @BeforeEach
    void setUp() {
        product = products.save(new Product("Тестовая кружка", "Описание", "images/mug.svg", 500));
    }

    @Test
    void rendersCatalogWithContractAttributes() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk()).andExpect(view().name("items"))
                .andExpect(model().attributeExists("items", "paging", "search", "sort"))
                .andExpect(content().string(containsString("Тестовая кружка")))
                .andExpect(content().string(containsString("/images/mug.svg")));
        mvc.perform(get("/items").param("pageSize", "2").param("sort", "PRICE"))
                .andExpect(status().isOk()).andExpect(view().name("items"));
    }

    @Test
    void preservesFiltersInCatalogRedirect() throws Exception {
        mvc.perform(post("/items").param("id", product.getId().toString()).param("action", "PLUS")
                        .param("search", "cup & tea").param("sort", "PRICE").param("pageNumber", "2").param("pageSize", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items?search=cup+%26+tea&sort=PRICE&pageNumber=2&pageSize=2"));
    }

    @Test
    void rendersItemAndCartAfterChanges() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/items/{id}", product.getId()).session(session))
                .andExpect(status().isOk()).andExpect(view().name("item"));
        mvc.perform(post("/items/{id}", product.getId()).session(session).param("action", "PLUS"))
                .andExpect(status().isOk()).andExpect(view().name("item"));
        mvc.perform(get("/cart/items").session(session))
                .andExpect(status().isOk()).andExpect(view().name("cart"))
                .andExpect(model().attribute("total", 500L));
        mvc.perform(post("/cart/items").session(session).param("id", product.getId().toString()).param("action", "DELETE"))
                .andExpect(status().isOk()).andExpect(model().attribute("total", 0L));
        mvc.perform(get("/cart").session(session)).andExpect(status().isOk());
    }

    @Test
    void completesPurchaseAndDisplaysOrderPages() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/items/{id}", product.getId()).session(session).param("action", "PLUS"))
                .andExpect(status().isOk());
        String location = mvc.perform(post("/buy").session(session))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertNotNull(location);
        mvc.perform(get(location).session(session))
                .andExpect(status().isOk()).andExpect(view().name("order"))
                .andExpect(model().attribute("newOrder", true))
                .andExpect(content().string(containsString("Успешная покупка")))
                .andExpect(content().string(containsString("src=\"/images/mug.svg\"")))
                .andExpect(content().string(containsString("alt=\"Тестовая кружка\"")));
        mvc.perform(get("/orders").session(session))
                .andExpect(status().isOk()).andExpect(view().name("orders"))
                .andExpect(content().string(containsString("Тестовая кружка")));
        mvc.perform(get(location).session(new MockHttpSession())).andExpect(status().isNotFound());
        mvc.perform(get("/cart/items").session(session)).andExpect(model().attribute("total", 0L));
        mvc.perform(post("/buy").session(session)).andExpect(status().isBadRequest());
    }

    @Test
    void isolatesBrowserSessions() throws Exception {
        MockHttpSession first = new MockHttpSession();
        mvc.perform(post("/items/{id}", product.getId()).session(first).param("action", "PLUS"))
                .andExpect(status().isOk());
        mvc.perform(get("/cart/items").session(new MockHttpSession()))
                .andExpect(status().isOk()).andExpect(model().attribute("total", 0L));
    }

    @Test
    void rejectsInvalidParametersAndMissingResources() throws Exception {
        mvc.perform(get("/items").param("sort", "BAD")).andExpect(status().isBadRequest());
        mvc.perform(get("/items").param("pageNumber", "0")).andExpect(status().isBadRequest());
        mvc.perform(get("/items").param("pageSize", "3")).andExpect(status().isBadRequest());
        mvc.perform(get("/items/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/orders/999999")).andExpect(status().isNotFound());
        mvc.perform(post("/items").param("id", product.getId().toString())).andExpect(status().isBadRequest());
        mvc.perform(post("/items/{id}", product.getId()).param("action", "DELETE")).andExpect(status().isBadRequest());
    }

    @Test
    void returnsBadRequestForOffsetOutsideJpaRange() throws Exception {
        mvc.perform(get("/items").param("pageNumber", "2147483647").param("pageSize", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Смещение страницы превышает допустимый предел JPA"));
    }

    @Test
    void escapesProductTextInsteadOfRenderingExecutableMarkup() throws Exception {
        products.save(new Product("<script>alert(1)</script>", "<img src=x onerror=alert(1)>", "images/mug.svg", 100));

        mvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("<script>alert(1)</script>"))));
    }

    @Test
    void servesImageAndAcceptsProductImport() throws Exception {
        mvc.perform(get("/images/mug.svg")).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"));
        mvc.perform(post("/catalog/import").contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"title\":\"Imported\",\"description\":\"Text\",\"imgPath\":\"images/mug.svg\",\"price\":100}]"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.imported").value(1));
        mvc.perform(post("/catalog/import").contentType(MediaType.APPLICATION_JSON).content("[]"))
                .andExpect(status().isBadRequest());
    }
}
