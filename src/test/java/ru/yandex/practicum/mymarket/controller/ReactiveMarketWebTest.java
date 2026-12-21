package ru.yandex.practicum.mymarket.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.support.DatabaseTestSupport;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class ReactiveMarketWebTest extends DatabaseTestSupport {
    @Autowired
    private WebTestClient client;
    private Product product;
    private String cookie;

    @BeforeEach
    void setUp() {
        clean();
        product = product("Тестовая кружка", "Керамика для кофе", 500);
        var result = client.get().uri("/items").exchange().expectStatus().isOk()
                .expectBody(String.class).returnResult();
        cookie = result.getResponseCookies().getFirst("SESSION").getValue();
    }

    @Test
    void rendersCatalogAndItemWithImages() {
        client.get().uri("/").cookie("SESSION", cookie).exchange().expectStatus().isOk()
                .expectBody(String.class).value(html -> {
                    assertTrue(html.contains("Тестовая кружка"));
                    assertTrue(html.contains("/images/mug.svg"));
                });
        client.get().uri("/items/" + product.id()).cookie("SESSION", cookie)
                .exchange().expectStatus().isOk();
        client.get().uri("/images/mug.svg").exchange().expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith("image/svg+xml");
    }

    @Test
    void preservesEncodedFiltersOnRedirect() {
        client.post().uri("/items").cookie("SESSION", cookie)
                .body(BodyInserters.fromFormData("id", product.id().toString()).with("action", "PLUS")
                        .with("search", "cup & tea").with("sort", "PRICE").with("pageNumber", "2").with("pageSize", "2"))
                .exchange().expectStatus().is3xxRedirection()
                .expectHeader().location("/items?search=cup%20%26%20tea&sort=PRICE&pageNumber=2&pageSize=2");
    }

    @ParameterizedTest
    @CsvSource({"PLUS,3", "MINUS,1", "DELETE,0"})
    void redirectsCartChangesAndGetDoesNotRepeatMutation(String action, int count) {
        add();
        add();
        client.post().uri("/cart/items").cookie("SESSION", cookie)
                .body(BodyInserters.fromFormData("id", product.id().toString()).with("action", action))
                .exchange().expectStatus().is3xxRedirection().expectHeader().location("/cart/items");
        for (int refresh = 0; refresh < 2; refresh++) {
            client.get().uri("/cart/items").cookie("SESSION", cookie).exchange().expectStatus().isOk()
                    .expectBody(String.class).value(html -> {
                        if (count == 0) {
                            assertTrue(!html.contains("action=\"/buy\""));
                        } else {
                            assertTrue(html.contains(">" + count + "</span>"));
                            assertTrue(html.contains(String.valueOf(count * 500)));
                        }
                    });
        }
    }

    @Test
    void buysRendersOrdersAndIsolatesOtherSession() {
        add();
        for (int refresh = 0; refresh < 2; refresh++) {
            client.get().uri("/items/" + product.id()).cookie("SESSION", cookie)
                    .exchange().expectStatus().isOk();
        }
        var result = client.post().uri("/buy").cookie("SESSION", cookie).exchange()
                .expectStatus().is3xxRedirection().expectBody().returnResult();
        String orderUrl = result.getResponseHeaders().getFirst("Location");
        assertNotNull(orderUrl);
        client.get().uri(orderUrl).cookie("SESSION", cookie).exchange().expectStatus().isOk()
                .expectBody(String.class).value(html -> {
                    assertTrue(html.contains("Успешная покупка"));
                    assertTrue(html.contains("src=\"/images/mug.svg\""));
                    assertTrue(html.contains("500"));
                });
        client.get().uri("/orders").cookie("SESSION", cookie).exchange().expectStatus().isOk()
                .expectBody(String.class).value(html -> assertTrue(html.contains("Тестовая кружка")));
        client.get().uri(orderUrl).exchange().expectStatus().isNotFound();
        client.get().uri("/cart").cookie("SESSION", cookie).exchange().expectStatus().isOk()
                .expectBody(String.class).value(html -> assertTrue(!html.contains("action=\"/buy\"")));
        client.post().uri("/buy").cookie("SESSION", cookie).exchange().expectStatus().isBadRequest();
    }

    @Test
    void acceptsQueryParametersForPostAndRejectsInvalidInput() {
        client.post().uri("/items/" + product.id() + "?action=PLUS").cookie("SESSION", cookie)
                .exchange().expectStatus().is3xxRedirection();
        client.get().uri("/items?pageNumber=2147483647&pageSize=100").exchange()
                .expectStatus().isBadRequest().expectBody().jsonPath("$.message")
                .isEqualTo("Смещение страницы превышает допустимый предел");
        client.get().uri("/items?pageSize=3").exchange().expectStatus().isBadRequest();
        client.get().uri("/items?sort=BAD").exchange().expectStatus().isBadRequest();
        client.get().uri("/items/999999").exchange().expectStatus().isNotFound();
        client.post().uri("/items/" + product.id()).cookie("SESSION", cookie)
                .body(BodyInserters.fromFormData("action", "DELETE")).exchange().expectStatus().isBadRequest();
        client.post().uri("/cart/items").body(BodyInserters.fromFormData("action", "PLUS"))
                .exchange().expectStatus().isBadRequest();
    }

    @Test
    void importsProductsAndEscapesMarkup() {
        client.post().uri("/catalog/import").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("[{\"title\":\"<script>alert(1)</script>\",\"description\":\"Text\",\"imgPath\":\"images/mug.svg\",\"price\":100}]")
                .exchange().expectStatus().isCreated().expectBody().jsonPath("$.imported").isEqualTo(1);
        client.get().uri("/items").exchange().expectStatus().isOk().expectBody(String.class)
                .value(html -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")));
        client.post().uri("/catalog/import").contentType(MediaType.APPLICATION_JSON).bodyValue("[]")
                .exchange().expectStatus().isBadRequest();
    }

    private void add() {
        client.post().uri("/items/" + product.id()).cookie("SESSION", cookie)
                .body(BodyInserters.fromFormData("action", "PLUS"))
                .exchange().expectStatus().is3xxRedirection()
                .expectHeader().location("/items/" + product.id());
    }
}
