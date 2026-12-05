package ru.yandex.practicum.mymarket.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.yandex.practicum.mymarket.model.PurchaseOrder;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<PurchaseOrder, Long> {
    @EntityGraph(attributePaths = "items")
    List<PurchaseOrder> findByCartIdOrderByIdDesc(String cartId);

    @EntityGraph(attributePaths = "items")
    Optional<PurchaseOrder> findByIdAndCartId(long id, String cartId);
}
