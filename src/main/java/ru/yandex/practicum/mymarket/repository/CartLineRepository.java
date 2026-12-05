package ru.yandex.practicum.mymarket.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.yandex.practicum.mymarket.model.CartLine;

import java.util.List;
import java.util.Optional;

public interface CartLineRepository extends JpaRepository<CartLine, Long> {
    @EntityGraph(attributePaths = "product")
    List<CartLine> findByCartIdOrderByIdAsc(String cartId);

    @EntityGraph(attributePaths = "product")
    Optional<CartLine> findByCartIdAndProductId(String cartId, long productId);
}
