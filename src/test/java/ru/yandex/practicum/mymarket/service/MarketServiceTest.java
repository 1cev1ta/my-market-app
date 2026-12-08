package ru.yandex.practicum.mymarket.service;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import ru.yandex.practicum.mymarket.dto.ProductInput;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.repository.ProductRepository;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Sql("/clean.sql")
class MarketServiceTest {
    @Autowired
    private CatalogService catalog;
    @Autowired
    private CartService carts;
    @Autowired
    private OrderService orders;
    @Autowired
    private ProductRepository products;
    @Autowired
    private JdbcTemplate jdbc;

    private String cartId;
    private Product product;

    @BeforeEach
    void setUp() {
        cartId = carts.create();
        product = products.save(new Product("Кружка", "Керамика для кофе", "images/mug.svg", 500));
    }

    @Test
    void changesQuantitiesAndRemovesLastUnit() {
        carts.change(cartId, product.getId(), CartAction.PLUS);
        carts.change(cartId, product.getId(), CartAction.PLUS);
        assertEquals(1000, carts.get(cartId).total());
        assertEquals(2, carts.get(cartId).items().getFirst().count());
        carts.change(cartId, product.getId(), CartAction.MINUS);
        assertEquals(1, carts.get(cartId).items().getFirst().count());
        carts.change(cartId, product.getId(), CartAction.MINUS);
        carts.change(cartId, product.getId(), CartAction.MINUS);
        assertTrue(carts.get(cartId).items().isEmpty());
        assertEquals(0, carts.get(cartId).total());
    }

    @Test
    void deletesEntireCartLine() {
        carts.change(cartId, product.getId(), CartAction.PLUS);
        carts.change(cartId, product.getId(), CartAction.PLUS);
        carts.change(cartId, product.getId(), CartAction.DELETE);
        assertTrue(carts.get(cartId).items().isEmpty());
    }

    @Test
    void isolatesCartsAndOrders() {
        String other = carts.create();
        carts.change(cartId, product.getId(), CartAction.PLUS);
        assertTrue(carts.get(other).items().isEmpty());
        long id = orders.buy(cartId);
        assertTrue(orders.list(other).isEmpty());
        assertThrows(NotFoundException.class, () -> orders.get(other, id));
        assertEquals(1, orders.list(cartId).size());
    }

    @Test
    void purchasesAllItemsAndClearsCart() {
        Product second = products.save(new Product("Чай", "Описание", "images/mug.svg", 300));
        carts.change(cartId, product.getId(), CartAction.PLUS);
        carts.change(cartId, product.getId(), CartAction.PLUS);
        carts.change(cartId, second.getId(), CartAction.PLUS);
        var order = orders.get(cartId, orders.buy(cartId));
        assertEquals(1300, order.totalSum());
        assertEquals(2, order.items().size());
        assertEquals(2, order.items().getFirst().count());
        assertTrue(carts.get(cartId).items().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> orders.buy(cartId));
        assertEquals(1, orders.list(cartId).size());
    }

    @Test
    void preservesOrderSnapshotsAfterCatalogChanges() {
        carts.change(cartId, product.getId(), CartAction.PLUS);
        long id = orders.buy(cartId);
        jdbc.update("UPDATE products SET title = ?, price = ?, image_path = ? WHERE id = ?",
                "Другой товар", 999L, "images/ball.svg", product.getId());
        var order = orders.get(cartId, id);
        assertEquals("Кружка", order.items().getFirst().title());
        assertEquals(500, order.items().getFirst().price());
        assertEquals("images/mug.svg", order.items().getFirst().imgPath());
        assertEquals("images/mug.svg", orders.list(cartId).getFirst().items().getFirst().imgPath());
        assertEquals(500, order.totalSum());
    }

    @Test
    void rollsBackPurchaseWhenOrderLineCannotBeSaved() {
        carts.change(cartId, product.getId(), CartAction.PLUS);
        jdbc.execute("ALTER TABLE order_lines ADD CONSTRAINT test_block_order CHECK (quantity < 1)");
        try {
            assertThrows(DataIntegrityViolationException.class, () -> orders.buy(cartId));
            assertEquals(1, carts.get(cartId).items().getFirst().count());
            assertTrue(orders.list(cartId).isEmpty());
        } finally {
            jdbc.execute("ALTER TABLE order_lines DROP CONSTRAINT test_block_order");
        }
    }

    @Test
    void searchesTitleAndDescriptionWithoutTreatingWildcardsAsPatterns() {
        products.save(new Product("100% чай", "Особый напиток", "images/mug.svg", 200));
        assertEquals("Кружка", catalog.find(cartId, "КОФЕ", SortMode.NO, 1, 5).items().getFirst().getFirst().title());
        assertEquals("100% чай", catalog.find(cartId, "%", SortMode.NO, 1, 5).items().getFirst().getFirst().title());
        assertTrue(catalog.find(cartId, "_", SortMode.NO, 1, 5).items().isEmpty());
    }

    @Test
    void sortsPaginatesAndPadsRows() {
        products.save(new Product("Арбуз", "Описание", "images/ball.svg", 100));
        products.save(new Product("Яблоко", "Описание", "images/ball.svg", 300));
        var first = catalog.find(cartId, "", SortMode.PRICE, 1, 2);
        assertEquals(3, first.items().getFirst().size());
        assertEquals("Арбуз", first.items().getFirst().getFirst().title());
        assertEquals(-1, first.items().getFirst().get(2).id());
        assertTrue(first.paging().hasNext());
        assertFalse(first.paging().hasPrevious());
        var last = catalog.find(cartId, "", SortMode.PRICE, 2, 2);
        assertEquals(product.getId().longValue(), last.items().getFirst().getFirst().id());
        assertFalse(last.paging().hasNext());
        assertTrue(last.paging().hasPrevious());
        assertEquals("Арбуз", catalog.find(cartId, "", SortMode.ALPHA, 1, 5).items().getFirst().getFirst().title());
        assertTrue(catalog.find(cartId, "", SortMode.NO, 10, 5).items().isEmpty());
    }

    @Test
    void rejectsInvalidPagesAndMissingProducts() {
        assertThrows(IllegalArgumentException.class, () -> catalog.find(cartId, "", SortMode.NO, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> catalog.find(cartId, "", SortMode.NO, 1, 3));
        assertThrows(InvalidPaginationException.class,
                () -> catalog.find(cartId, "", SortMode.NO, Integer.MAX_VALUE, 100));
        assertThrows(NotFoundException.class, () -> catalog.get(cartId, Long.MAX_VALUE));
        assertThrows(NotFoundException.class, () -> carts.change(cartId, Long.MAX_VALUE, CartAction.PLUS));
    }

    @Test
    void acceptsOffsetImmediatelyBelowJpaLimit() {
        int lastPage = Integer.MAX_VALUE / 2 + 1;
        var page = catalog.find(cartId, "", SortMode.NO, lastPage, 2);

        assertEquals(lastPage, page.paging().pageNumber());
        assertTrue(page.items().isEmpty());
        assertTrue(page.paging().hasPrevious());
        assertFalse(page.paging().hasNext());
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 5, 10, 20, 50, 100})
    void rejectsFirstPageBeyondJpaOffsetLimit(int pageSize) {
        int lastPage = Integer.MAX_VALUE / pageSize + 1;
        assertTrue(catalog.find(cartId, "", SortMode.NO, lastPage, pageSize).items().isEmpty());
        assertThrows(InvalidPaginationException.class,
                () -> catalog.find(cartId, "", SortMode.NO, lastPage + 1, pageSize));
    }

    @Test
    void importsProductsAtomicallyAndValidatesInput() {
        var valid = new ProductInput("Термос", "Описание", "images/thermos.svg", 800);
        var invalid = new ProductInput("", "Описание", "../file.svg", -1);
        assertThrows(ConstraintViolationException.class, () -> catalog.importProducts(List.of(valid, invalid)));
        assertEquals(1, products.count());
        assertEquals(1, catalog.importProducts(List.of(valid)));
        assertEquals(2, products.count());
        assertThrows(IllegalArgumentException.class, () -> catalog.importProducts(List.of()));
    }

    @Test
    void serializesConcurrentCartUpdates() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Boolean> add = () -> {
                start.await();
                carts.change(cartId, product.getId(), CartAction.PLUS);
                return true;
            };
            var first = executor.submit(add);
            var second = executor.submit(add);
            start.countDown();
            assertTrue(first.get(10, TimeUnit.SECONDS));
            assertTrue(second.get(10, TimeUnit.SECONDS));
        }
        assertEquals(2, carts.get(cartId).items().getFirst().count());
    }

    @Test
    void rejectsQuantityAboveLimitWithoutChangingCart() {
        carts.change(cartId, product.getId(), CartAction.PLUS);
        jdbc.update("UPDATE cart_lines SET quantity = 999 WHERE cart_id = ?", cartId);

        assertThrows(IllegalArgumentException.class,
                () -> carts.change(cartId, product.getId(), CartAction.PLUS));

        assertEquals(999, carts.get(cartId).items().getFirst().count());
        assertEquals(499500, carts.get(cartId).total());
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 5, 10, 20, 50, 100})
    void supportsEveryRequiredPageSize(int pageSize) {
        var page = catalog.find(cartId, "", SortMode.NO, 1, pageSize);

        assertEquals(pageSize, page.paging().pageSize());
        assertEquals(1, page.paging().pageNumber());
        assertFalse(page.paging().hasNext());
        assertEquals(3, page.items().getFirst().size());
    }

    @Test
    void preventsDuplicatePurchaseOnConcurrentRequests() throws Exception {
        carts.change(cartId, product.getId(), CartAction.PLUS);
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Boolean> buy = () -> {
                start.await();
                try {
                    orders.buy(cartId);
                    return true;
                } catch (IllegalArgumentException exception) {
                    return false;
                }
            };
            var first = executor.submit(buy);
            var second = executor.submit(buy);
            start.countDown();
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, orders.list(cartId).size());
        assertTrue(carts.get(cartId).items().isEmpty());
    }
}
