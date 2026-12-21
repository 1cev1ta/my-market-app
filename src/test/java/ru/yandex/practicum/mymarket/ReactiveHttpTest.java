package ru.yandex.practicum.mymarket;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpCookie;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.r2dbc.url=r2dbc:h2:mem:///market-http;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
class ReactiveHttpTest {
    @Autowired
    private WebTestClient client;

    @Test
    void purchasesThroughNettyAndKeepsSessionBetweenRequests() {
        var home = client.get().uri("/items").exchange().expectStatus().isOk()
                .expectBody(String.class).returnResult();
        HttpCookie session = home.getResponseCookies().getFirst("SESSION");
        assertNotNull(session);
        String cookie = session.getValue();

        client.post().uri("/items/1").cookie("SESSION", cookie)
                .body(BodyInserters.fromFormData("action", "PLUS"))
                .exchange().expectStatus().is3xxRedirection().expectHeader().location("/items/1");
        for (int refresh = 0; refresh < 2; refresh++) {
            client.get().uri("/items/1").cookie("SESSION", cookie)
                    .exchange().expectStatus().isOk();
        }
        var bought = client.post().uri("/buy").cookie("SESSION", cookie)
                .exchange().expectStatus().is3xxRedirection().expectBody().returnResult();
        String location = bought.getResponseHeaders().getFirst("Location");
        assertNotNull(location);

        client.get().uri(location).cookie("SESSION", cookie).exchange().expectStatus().isOk()
                .expectBody(String.class).value(html -> {
                    assertTrue(html.contains("Успешная покупка"));
                    assertTrue(html.contains("src=\"/images/backpack.svg\""));
                    assertTrue(html.contains("3500"));
                });
        client.get().uri(location).exchange().expectStatus().isNotFound();
        client.get().uri("/cart/items").cookie("SESSION", cookie).exchange().expectStatus().isOk()
                .expectBody(String.class).value(html -> assertTrue(!html.contains("action=\"/buy\"")));
        client.post().uri("/buy").cookie("SESSION", cookie).exchange().expectStatus().isBadRequest();
    }
}
