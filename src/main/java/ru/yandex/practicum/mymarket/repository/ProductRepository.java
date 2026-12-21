package ru.yandex.practicum.mymarket.repository;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import ru.yandex.practicum.mymarket.model.Product;

public interface ProductRepository extends ReactiveCrudRepository<Product, Long> {
}
