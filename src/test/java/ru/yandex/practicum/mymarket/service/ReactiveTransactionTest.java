package ru.yandex.practicum.mymarket.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.test.publisher.TestPublisher;
import ru.yandex.practicum.mymarket.model.OrderLine;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.repository.CartLineRepository;
import ru.yandex.practicum.mymarket.repository.CartRepository;
import ru.yandex.practicum.mymarket.repository.OrderLineRepository;
import ru.yandex.practicum.mymarket.repository.OrderRepository;
import ru.yandex.practicum.mymarket.repository.MarketQueryRepository;
import ru.yandex.practicum.mymarket.support.DatabaseTestSupport;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class ReactiveTransactionTest extends DatabaseTestSupport {
    @Autowired
    private CartService carts;
    @Autowired
    private OrderService orders;
    @Autowired
    private CartRepository cartRepository;
    @Autowired
    private CartLineRepository cartLines;
    @Autowired
    private TransactionalOperator transactions;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private MarketQueryRepository queries;
    private String cartId;
    private Product product;

    @BeforeEach
    void setUp() {
        clean();
        cartId = carts.ensureExists(UUID.randomUUID().toString()).block(Duration.ofSeconds(10));
        product = product("Кружка", "Описание", 500);
    }

    @Test
    void rollsBackPurchaseWhenSubscriptionIsCancelledAfterOrderCreation() {
        carts.change(cartId, product.id(), CartAction.PLUS).block(Duration.ofSeconds(10));
        TestPublisher<OrderLine> pending = TestPublisher.create();
        CountDownLatch savingLine = new CountDownLatch(1);
        OrderLineRepository delayedLines = mock(OrderLineRepository.class);
        when(delayedLines.save(any())).thenReturn(pending.mono().doOnSubscribe(subscription -> savingLine.countDown()));
        OrderService service = new OrderService(cartRepository, cartLines, queries,
                orderRepository, delayedLines, transactions);

        StepVerifier.create(service.buy(cartId))
                .then(() -> {
                    try {
                        assertTrue(savingLine.await(10, TimeUnit.SECONDS));
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(exception);
                    }
                })
                .then(pending::assertWasSubscribed)
                .thenCancel().verify();

        StepVerifier.create(orders.list(cartId))
                .assertNext(found -> assertEquals(0, found.size())).verifyComplete();
        StepVerifier.create(carts.get(cartId))
                .assertNext(cart -> assertEquals(1, cart.items().getFirst().count())).verifyComplete();
    }

    @Test
    void doesNotWriteUntilSubscribed() {
        Mono<Void> change = carts.change(cartId, product.id(), CartAction.PLUS);
        StepVerifier.create(cartLines.count()).expectNext(0L).verifyComplete();
        StepVerifier.create(change).verifyComplete();
        StepVerifier.create(cartLines.findByCartIdAndProductId(cartId, product.id()))
                .assertNext(line -> assertEquals(1, line.quantity())).verifyComplete();
    }
}
