package ru.yandex.practicum.mymarket.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.dto.CartDto;
import ru.yandex.practicum.mymarket.model.CartLine;
import ru.yandex.practicum.mymarket.repository.CartLineRepository;
import ru.yandex.practicum.mymarket.repository.CartRepository;
import ru.yandex.practicum.mymarket.repository.MarketQueryRepository;
import ru.yandex.practicum.mymarket.repository.ProductRepository;

@Service
public class CartService {
    private final CartRepository carts;
    private final CartLineRepository lines;
    private final ProductRepository products;
    private final MarketQueryRepository queries;
    private final DatabaseClient database;
    private final TransactionalOperator transactions;

    public CartService(CartRepository carts, CartLineRepository lines, ProductRepository products,
                       MarketQueryRepository queries, DatabaseClient database, TransactionalOperator transactions) {
        this.carts = carts;
        this.lines = lines;
        this.products = products;
        this.queries = queries;
        this.database = database;
        this.transactions = transactions;
    }

    public Mono<String> ensureExists(String cartId) {
        return carts.findById(cartId).map(cart -> cart.id())
                .switchIfEmpty(Mono.defer(() -> database.sql("INSERT INTO carts (id) VALUES (:id)")
                        .bind("id", cartId).fetch().rowsUpdated().thenReturn(cartId)
                        .onErrorResume(DuplicateKeyException.class,
                                exception -> carts.findById(cartId).map(cart -> cart.id()))));
    }

    public Mono<CartDto> get(String cartId) {
        return queries.findCartItems(cartId).collectList().map(items -> {
            long total = items.stream().mapToLong(item -> Math.multiplyExact(item.price(), item.count()))
                    .reduce(0L, Math::addExact);
            return new CartDto(items, total);
        });
    }

    public Mono<Void> change(String cartId, long productId, CartAction action) {
        return Mono.defer(() -> carts.findForUpdate(cartId)
                .switchIfEmpty(Mono.error(new NotFoundException("Корзина не найдена")))
                .then(products.findById(productId)
                        .switchIfEmpty(Mono.error(new NotFoundException("Товар не найден"))))
                .flatMap(product -> switch (action) {
                    case PLUS -> lines.findByCartIdAndProductId(cartId, productId)
                            .map(CartLine::increase)
                            .switchIfEmpty(Mono.fromSupplier(() -> new CartLine(null, cartId, productId, 1)))
                            .flatMap(lines::save).then();
                    case MINUS -> lines.findByCartIdAndProductId(cartId, productId)
                            .flatMap(line -> line.quantity() == 1
                                    ? lines.delete(line) : lines.save(line.decrease()).then());
                    case DELETE -> lines.findByCartIdAndProductId(cartId, productId).flatMap(lines::delete);
                })).as(transactions::transactional);
    }
}
