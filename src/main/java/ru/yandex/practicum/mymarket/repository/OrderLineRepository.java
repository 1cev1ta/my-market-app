package ru.yandex.practicum.mymarket.repository;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import ru.yandex.practicum.mymarket.model.OrderLine;
import java.util.Collection;

public interface OrderLineRepository extends ReactiveCrudRepository<OrderLine, Long> {
    Flux<OrderLine> findByOrderIdOrderByIdAsc(long orderId);
    Flux<OrderLine> findByOrderIdInOrderByIdAsc(Collection<Long> orderIds);
}
