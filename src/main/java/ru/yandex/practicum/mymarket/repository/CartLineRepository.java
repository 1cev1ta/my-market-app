package ru.yandex.practicum.mymarket.repository;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.model.CartLine;

public interface CartLineRepository extends ReactiveCrudRepository<CartLine, Long> {
    Mono<CartLine> findByCartIdAndProductId(String cartId, long productId);
    Mono<Void> deleteByCartId(String cartId);
}
