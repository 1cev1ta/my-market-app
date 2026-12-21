package ru.yandex.practicum.mymarket.service;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;
import ru.yandex.practicum.mymarket.dto.ProductInput;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.support.DatabaseTestSupport;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class ReactiveMarketServiceTest extends DatabaseTestSupport {
    @Autowired
    private CartService carts;
    @Autowired
    private CatalogService catalog;
    @Autowired
    private OrderService orders;
    private String cartId;
    private Product product;

    @BeforeEach
    void setUp() {
        clean();
        cartId = carts.ensureExists(UUID.randomUUID().toString()).block(Duration.ofSeconds(10));
        product = product("Кружка", "Керамика для кофе", 500);
    }

    @Test
    void changesQuantityAndDeletesLastUnit() {
        StepVerifier.create(carts.change(cartId, product.id(), CartAction.PLUS)
                        .then(carts.change(cartId, product.id(), CartAction.PLUS)).then(carts.get(cartId)))
                .assertNext(cart -> {
                    assertEquals(1000, cart.total());
                    assertEquals(2, cart.items().getFirst().count());
                }).verifyComplete();
        StepVerifier.create(carts.change(cartId, product.id(), CartAction.MINUS)
                        .then(carts.change(cartId, product.id(), CartAction.MINUS))
                        .then(carts.change(cartId, product.id(), CartAction.MINUS)).then(carts.get(cartId)))
                .assertNext(cart -> { assertEquals(0, cart.total()); assertTrue(cart.items().isEmpty()); })
                .verifyComplete();
    }

    @Test
    void deletesEntireLine() {
        StepVerifier.create(carts.change(cartId, product.id(), CartAction.PLUS)
                        .then(carts.change(cartId, product.id(), CartAction.DELETE)).then(carts.get(cartId)))
                .assertNext(cart -> assertTrue(cart.items().isEmpty())).verifyComplete();
    }

    @Test
    void rejectsQuantityOverflowWithoutChangingCart() {
        carts.change(cartId, product.id(), CartAction.PLUS).block(Duration.ofSeconds(10));
        database.sql("UPDATE cart_lines SET quantity=999 WHERE cart_id=:id").bind("id", cartId)
                .fetch().rowsUpdated().block(Duration.ofSeconds(10));
        StepVerifier.create(carts.change(cartId, product.id(), CartAction.PLUS))
                .expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(carts.get(cartId)).assertNext(cart -> assertEquals(999, cart.items().getFirst().count()))
                .verifyComplete();
    }

    @Test
    void purchasesAndClearsCartWithSnapshots() {
        long orderId = carts.change(cartId, product.id(), CartAction.PLUS)
                .then(carts.change(cartId, product.id(), CartAction.PLUS)).then(orders.buy(cartId))
                .block(Duration.ofSeconds(10));
        database.sql("UPDATE products SET title='Changed', price=999, image_path='images/ball.svg' WHERE id=:id")
                .bind("id", product.id()).fetch().rowsUpdated().block(Duration.ofSeconds(10));
        StepVerifier.create(orders.get(cartId, orderId)).assertNext(order -> {
            assertEquals(1000, order.totalSum());
            assertEquals("Кружка", order.items().getFirst().title());
            assertEquals("images/mug.svg", order.items().getFirst().imgPath());
            assertEquals(500, order.items().getFirst().price());
            assertEquals(2, order.items().getFirst().count());
        }).verifyComplete();
        StepVerifier.create(carts.get(cartId)).assertNext(cart -> assertTrue(cart.items().isEmpty())).verifyComplete();
        StepVerifier.create(orders.buy(cartId)).expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(orders.list(cartId)).assertNext(found -> assertEquals(1, found.size())).verifyComplete();
    }

    @Test
    void isolatesCartsAndOrders() {
        String other = carts.ensureExists(UUID.randomUUID().toString()).block(Duration.ofSeconds(10));
        long orderId = carts.change(cartId, product.id(), CartAction.PLUS).then(orders.buy(cartId))
                .block(Duration.ofSeconds(10));
        StepVerifier.create(carts.get(other)).assertNext(cart -> assertTrue(cart.items().isEmpty())).verifyComplete();
        StepVerifier.create(orders.list(other)).assertNext(found -> assertTrue(found.isEmpty())).verifyComplete();
        StepVerifier.create(orders.get(other, orderId)).expectError(NotFoundException.class).verify();
    }

    @Test
    void rollsBackPurchaseWhenSavingOrderLineFails() {
        carts.change(cartId, product.id(), CartAction.PLUS).block(Duration.ofSeconds(10));
        execute("ALTER TABLE order_lines ADD CONSTRAINT test_reject_order CHECK (quantity < 1)")
                .block(Duration.ofSeconds(10));
        try {
            StepVerifier.create(orders.buy(cartId)).expectError(DataIntegrityViolationException.class).verify();
            StepVerifier.create(carts.get(cartId)).assertNext(cart -> assertEquals(1, cart.items().size())).verifyComplete();
            StepVerifier.create(orders.list(cartId)).assertNext(found -> assertTrue(found.isEmpty())).verifyComplete();
        } finally {
            execute("ALTER TABLE order_lines DROP CONSTRAINT test_reject_order").block(Duration.ofSeconds(10));
        }
    }

    @Test
    void searchesTitleDescriptionAndEscapesWildcards() {
        product("100% чай", "Напиток", 100);
        product("under_score", "Описание", 200);
        StepVerifier.create(catalog.find(cartId, "КОФЕ", SortMode.NO, 1, 5))
                .assertNext(page -> assertEquals(product.id().longValue(), page.items().getFirst().getFirst().id())).verifyComplete();
        StepVerifier.create(catalog.find(cartId, "%", SortMode.NO, 1, 5))
                .assertNext(page -> assertEquals("100% чай", page.items().getFirst().getFirst().title())).verifyComplete();
        StepVerifier.create(catalog.find(cartId, "_", SortMode.NO, 1, 5))
                .assertNext(page -> assertEquals("under_score", page.items().getFirst().getFirst().title())).verifyComplete();
    }

    @Test
    void sortsPaginatesAndPadsRows() {
        product("Арбуз", "Описание", 100);
        product("Яблоко", "Описание", 200);
        StepVerifier.create(catalog.find(cartId, "", SortMode.PRICE, 1, 2)).assertNext(page -> {
            assertEquals("Арбуз", page.items().getFirst().getFirst().title());
            assertEquals(-1, page.items().getFirst().get(2).id());
            assertTrue(page.paging().hasNext());
            assertFalse(page.paging().hasPrevious());
        }).verifyComplete();
        StepVerifier.create(catalog.find(cartId, "", SortMode.PRICE, 2, 2)).assertNext(page -> {
            assertEquals("Кружка", page.items().getFirst().getFirst().title());
            assertFalse(page.paging().hasNext());
            assertTrue(page.paging().hasPrevious());
        }).verifyComplete();
        StepVerifier.create(catalog.find(cartId, "", SortMode.ALPHA, 1, 5))
                .assertNext(page -> assertEquals("Арбуз", page.items().getFirst().getFirst().title())).verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 5, 10, 20, 50, 100})
    void supportsPageSizesAndOffsetLimits(int size) {
        StepVerifier.create(catalog.find(cartId, "", SortMode.NO, 1, size))
                .assertNext(page -> assertEquals(size, page.paging().pageSize())).verifyComplete();
        int last = Integer.MAX_VALUE / size + 1;
        StepVerifier.create(catalog.find(cartId, "", SortMode.NO, last, size))
                .assertNext(page -> assertTrue(page.items().isEmpty())).verifyComplete();
        StepVerifier.create(catalog.find(cartId, "", SortMode.NO, last + 1, size))
                .expectError(InvalidPaginationException.class).verify();
    }

    @Test
    void rejectsInvalidPagesAndMissingProducts() {
        StepVerifier.create(catalog.find(cartId, "", SortMode.NO, 0, 5)).expectError(InvalidPaginationException.class).verify();
        StepVerifier.create(catalog.find(cartId, "", SortMode.NO, 1, 3)).expectError(InvalidPaginationException.class).verify();
        StepVerifier.create(catalog.get(cartId, Long.MAX_VALUE)).expectError(NotFoundException.class).verify();
        StepVerifier.create(carts.change(cartId, Long.MAX_VALUE, CartAction.PLUS)).expectError(NotFoundException.class).verify();
    }

    @Test
    void importsValidatedProductsAtomically() {
        var valid = new ProductInput("Термос", "Описание", "images/thermos.svg", 100);
        var invalid = new ProductInput("", "Описание", "../file.svg", -1);
        StepVerifier.create(catalog.importProducts(List.of(valid, invalid)))
                .expectError(ConstraintViolationException.class).verify();
        StepVerifier.create(products.count()).expectNext(1L).verifyComplete();
        StepVerifier.create(catalog.importProducts(List.of(valid))).expectNext(1).verifyComplete();
        StepVerifier.create(products.count()).expectNext(2L).verifyComplete();
    }

    @Test
    void serializesConcurrentUpdates() {
        StepVerifier.create(Flux.range(0, 8).flatMap(index -> carts.change(cartId, product.id(), CartAction.PLUS)
                        .subscribeOn(Schedulers.parallel()), 8).then(carts.get(cartId)))
                .assertNext(cart -> assertEquals(8, cart.items().getFirst().count()))
                .verifyComplete();
    }

    @Test
    void preventsConcurrentDuplicatePurchase() {
        carts.change(cartId, product.id(), CartAction.PLUS).block(Duration.ofSeconds(10));
        StepVerifier.create(Flux.range(0, 2).flatMap(index -> orders.buy(cartId).map(id -> true)
                                .onErrorResume(IllegalArgumentException.class, exception -> Mono.just(false))
                                .subscribeOn(Schedulers.parallel()), 2).collectList())
                .assertNext(results -> assertEquals(1L, results.stream().filter(Boolean::booleanValue).count()))
                .verifyComplete();
        StepVerifier.create(orders.list(cartId)).assertNext(found -> assertEquals(1, found.size())).verifyComplete();
    }
}
