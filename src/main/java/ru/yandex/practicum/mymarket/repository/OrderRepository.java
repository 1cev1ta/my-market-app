package ru.yandex.practicum.mymarket.repository;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.model.PurchaseOrder;

public interface OrderRepository extends ReactiveCrudRepository<PurchaseOrder, Long> {
    Flux<PurchaseOrder> findByCartIdOrderByIdDesc(String cartId);
    Mono<PurchaseOrder> findByIdAndCartId(long id, String cartId);
}
