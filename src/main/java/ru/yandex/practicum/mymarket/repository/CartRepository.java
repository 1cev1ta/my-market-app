package ru.yandex.practicum.mymarket.repository;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.model.Cart;

public interface CartRepository extends ReactiveCrudRepository<Cart, String> {
    @Query("SELECT id FROM carts WHERE id = :id FOR UPDATE")
    Mono<Cart> findForUpdate(String id);
}
