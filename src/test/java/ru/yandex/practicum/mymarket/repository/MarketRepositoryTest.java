package ru.yandex.practicum.mymarket.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import ru.yandex.practicum.mymarket.model.Cart;
import ru.yandex.practicum.mymarket.model.CartLine;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.model.PurchaseOrder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MarketRepositoryTest {
    @Autowired
    private TestEntityManager em;
    @Autowired
    private CartLineRepository lines;
    @Autowired
    private OrderRepository orders;

    @Test
    void loadsCartProductsAndFiltersByOwner() {
        Cart cart = em.persist(new Cart(UUID.randomUUID().toString()));
        Product product = em.persist(new Product("Товар", "Описание", "images/mug.svg", 300));
        em.persistAndFlush(new CartLine(cart, product));
        em.clear();
        var found = lines.findByCartIdOrderByIdAsc(cart.getId());
        assertEquals(1, found.size());
        assertEquals("Товар", found.getFirst().getProduct().getTitle());
        assertTrue(lines.findByCartIdOrderByIdAsc("other").isEmpty());
    }

    @Test
    void persistsOrderLinesAndChecksOrderOwner() {
        Cart cart = em.persist(new Cart(UUID.randomUUID().toString()));
        Product product = em.persist(new Product("Товар", "Описание", "images/mug.svg", 300));
        CartLine line = em.persist(new CartLine(cart, product));
        PurchaseOrder order = orders.saveAndFlush(new PurchaseOrder(cart, List.of(line)));
        long id = order.getId();
        em.clear();
        var found = orders.findByIdAndCartId(id, cart.getId()).orElseThrow();
        assertEquals(300, found.getTotalSum());
        assertEquals(1, found.getItems().size());
        assertEquals(product.getId().longValue(), found.getItems().getFirst().getProductId());
        assertTrue(orders.findByIdAndCartId(id, "other").isEmpty());
    }
}
