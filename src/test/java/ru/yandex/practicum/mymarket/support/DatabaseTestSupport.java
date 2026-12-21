package ru.yandex.practicum.mymarket.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.repository.ProductRepository;

import java.time.Duration;

public abstract class DatabaseTestSupport {
    @Autowired
    protected DatabaseClient database;
    @Autowired
    protected ProductRepository products;

    protected void clean() {
        execute("DELETE FROM order_lines").then(execute("DELETE FROM purchase_orders"))
                .then(execute("DELETE FROM cart_lines")).then(execute("DELETE FROM carts"))
                .then(execute("DELETE FROM products")).block(Duration.ofSeconds(10));
    }

    protected Mono<Long> execute(String sql) {
        return database.sql(sql).fetch().rowsUpdated();
    }

    protected Product product(String title, String description, long price) {
        return products.save(new Product(null, title, description, "images/mug.svg", price))
                .block(Duration.ofSeconds(10));
    }
}
