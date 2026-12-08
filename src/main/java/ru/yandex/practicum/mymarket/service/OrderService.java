package ru.yandex.practicum.mymarket.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.mymarket.dto.OrderDto;
import ru.yandex.practicum.mymarket.dto.OrderItemDto;
import ru.yandex.practicum.mymarket.model.PurchaseOrder;
import ru.yandex.practicum.mymarket.repository.CartRepository;
import ru.yandex.practicum.mymarket.repository.CartLineRepository;
import ru.yandex.practicum.mymarket.repository.OrderRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class OrderService {
    private final CartRepository carts;
    private final CartLineRepository lines;
    private final OrderRepository orders;

    public OrderService(CartRepository carts, CartLineRepository lines, OrderRepository orders) {
        this.carts = carts;
        this.lines = lines;
        this.orders = orders;
    }

    @Transactional
    public long buy(String cartId) {
        var cart = carts.findForUpdate(cartId).orElseThrow(() -> new NotFoundException("Корзина не найдена"));
        var cartLines = lines.findByCartIdOrderByIdAsc(cartId);
        var order = orders.saveAndFlush(new PurchaseOrder(cart, cartLines));
        lines.deleteAll(cartLines);
        return order.getId();
    }

    public List<OrderDto> list(String cartId) {
        return orders.findByCartIdOrderByIdDesc(cartId).stream().map(this::toDto).toList();
    }

    public OrderDto get(String cartId, long id) {
        return orders.findByIdAndCartId(id, cartId).map(this::toDto)
                .orElseThrow(() -> new NotFoundException("Заказ не найден"));
    }

    private OrderDto toDto(PurchaseOrder order) {
        return new OrderDto(order.getId(), order.getItems().stream().map(line -> new OrderItemDto(
                line.getProductId(), line.getTitle(), line.getImagePath(), line.getPrice(), line.getQuantity())).toList(),
                order.getTotalSum());
    }
}
