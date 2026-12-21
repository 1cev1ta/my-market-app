package ru.yandex.practicum.mymarket.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import reactor.test.StepVerifier;
import ru.yandex.practicum.mymarket.model.CartLine;
import ru.yandex.practicum.mymarket.model.OrderLine;
import ru.yandex.practicum.mymarket.model.PurchaseOrder;
import ru.yandex.practicum.mymarket.support.DatabaseTestSupport;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataR2dbcTest
@Import(MarketQueryRepository.class)
@ActiveProfiles("test")
class ReactiveRepositoryTest extends DatabaseTestSupport {
    @Autowired
    private CartLineRepository lines;
    @Autowired
    private MarketQueryRepository queries;
    @Autowired
    private OrderRepository orders;
    @Autowired
    private OrderLineRepository orderLines;

    @BeforeEach
    void setUp() {
        clean();
        execute("INSERT INTO carts(id) VALUES ('cart')").block(Duration.ofSeconds(10));
    }

    @Test
    void joinsProductsAndCartQuantities() {
        var product = product("Товар", "Описание", 300);
        StepVerifier.create(lines.save(new CartLine(null, "cart", product.id(), 2))
                        .thenMany(queries.findCartItems("cart")))
                .assertNext(item -> { assertEquals("Товар", item.title()); assertEquals(2, item.count()); })
                .verifyComplete();
        StepVerifier.create(queries.findCartItems("other")).verifyComplete();
    }

    @Test
    void storesOrderSnapshotsAndChecksOwner() {
        var product = product("Товар", "Описание", 300);
        var order = orders.save(new PurchaseOrder(null, "cart", Instant.now(), 300)).block(Duration.ofSeconds(10));
        StepVerifier.create(orderLines.save(new OrderLine(null, order.id(), product.id(), product.title(),
                                product.imagePath(), product.price(), 1))
                        .thenMany(orderLines.findByOrderIdInOrderByIdAsc(List.of(order.id()))))
                .assertNext(line -> assertEquals("images/mug.svg", line.imagePath())).verifyComplete();
        StepVerifier.create(orders.findByIdAndCartId(order.id(), "other")).verifyComplete();
    }
}
