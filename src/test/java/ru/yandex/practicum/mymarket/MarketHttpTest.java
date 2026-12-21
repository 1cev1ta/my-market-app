package ru.yandex.practicum.mymarket;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:market-http;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
class MarketHttpTest {
    @LocalServerPort
    private int port;

    @Test
    void buysThroughRealHttpWithSessionCookie() throws Exception {
        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            String base = "http://localhost:" + port;
            var page = client.send(HttpRequest.newBuilder(URI.create(base + "/items")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, page.statusCode());
            assertTrue(page.body().contains("Рюкзак"));
            var add = client.send(HttpRequest.newBuilder(URI.create(base + "/items/1"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .POST(HttpRequest.BodyPublishers.ofString("action=PLUS")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(302, add.statusCode());
            URI itemUri = URI.create(base).resolve(add.headers().firstValue("Location").orElseThrow());
            for (int refresh = 0; refresh < 2; refresh++) {
                var item = client.send(HttpRequest.newBuilder(itemUri).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(200, item.statusCode());
            }
            var buy = client.send(HttpRequest.newBuilder(URI.create(base + "/buy"))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, buy.statusCode());
            String location = buy.headers().firstValue("Location").orElseThrow();
            URI orderUri = URI.create(base).resolve(location);
            var order = client.send(HttpRequest.newBuilder(orderUri).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, order.statusCode());
            assertTrue(order.body().contains("Успешная покупка"));
            assertTrue(order.body().contains("3500"));
            assertTrue(order.body().contains("src=\"/images/backpack.svg\""));
        }
    }
}
