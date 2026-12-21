package ru.yandex.practicum.mymarket.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.dto.ItemDto;
import ru.yandex.practicum.mymarket.dto.OrderDto;
import ru.yandex.practicum.mymarket.dto.OrderItemDto;
import ru.yandex.practicum.mymarket.model.OrderLine;
import ru.yandex.practicum.mymarket.model.PurchaseOrder;
import ru.yandex.practicum.mymarket.repository.CartLineRepository;
import ru.yandex.practicum.mymarket.repository.CartRepository;
import ru.yandex.practicum.mymarket.repository.MarketQueryRepository;
import ru.yandex.practicum.mymarket.repository.OrderLineRepository;
import ru.yandex.practicum.mymarket.repository.OrderRepository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private final CartRepository carts;
    private final CartLineRepository cartLines;
    private final MarketQueryRepository queries;
    private final OrderRepository orders;
    private final OrderLineRepository orderLines;
    private final TransactionalOperator transactions;

    public OrderService(CartRepository carts, CartLineRepository cartLines, MarketQueryRepository queries,
                        OrderRepository orders, OrderLineRepository orderLines, TransactionalOperator transactions) {
        this.carts = carts;
        this.cartLines = cartLines;
        this.queries = queries;
        this.orders = orders;
        this.orderLines = orderLines;
        this.transactions = transactions;
    }

    public Mono<Long> buy(String cartId) {
        return carts.findForUpdate(cartId).switchIfEmpty(Mono.error(new NotFoundException("Корзина не найдена")))
                .thenMany(queries.findCartItems(cartId)).collectList()
                .flatMap(items -> {
                    if (items.isEmpty()) {
                        return Mono.error(new IllegalArgumentException("Корзина пуста"));
                    }
                    long total = items.stream().mapToLong(item -> Math.multiplyExact(item.price(), item.count()))
                            .reduce(0L, Math::addExact);
                    return orders.save(new PurchaseOrder(null, cartId, Instant.now(), total))
                            .flatMap(order -> Flux.fromIterable(items).concatMap(item -> orderLines.save(
                                            new OrderLine(null, order.id(), item.id(), item.title(), item.imgPath(),
                                                    item.price(), item.count())))
                                    .then(cartLines.deleteByCartId(cartId)).thenReturn(order.id()));
                }).as(transactions::transactional);
    }

    public Mono<List<OrderDto>> list(String cartId) {
        return orders.findByCartIdOrderByIdDesc(cartId).collectList().flatMap(found -> {
            if (found.isEmpty()) {
                return Mono.just(List.of());
            }
            return orderLines.findByOrderIdInOrderByIdAsc(found.stream().map(PurchaseOrder::id).toList())
                    .collectList().map(lines -> {
                        Map<Long, List<OrderLine>> byOrder = lines.stream().collect(Collectors.groupingBy(OrderLine::orderId));
                        return found.stream().map(order -> toDto(order, byOrder.getOrDefault(order.id(), List.of()))).toList();
                    });
        });
    }

    public Mono<OrderDto> get(String cartId, long id) {
        return orders.findByIdAndCartId(id, cartId).switchIfEmpty(Mono.error(new NotFoundException("Заказ не найден")))
                .flatMap(order -> orderLines.findByOrderIdOrderByIdAsc(id).collectList()
                        .map(lines -> toDto(order, lines)));
    }

    private OrderDto toDto(PurchaseOrder order, List<OrderLine> lines) {
        return new OrderDto(order.id(), lines.stream().map(line -> new OrderItemDto(line.productId(),
                line.title(), line.imagePath(), line.price(), line.quantity())).toList(), order.totalSum());
    }
}
