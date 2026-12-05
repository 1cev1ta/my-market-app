package ru.yandex.practicum.mymarket.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.mymarket.dto.CartDto;
import ru.yandex.practicum.mymarket.dto.ItemDto;
import ru.yandex.practicum.mymarket.model.Cart;
import ru.yandex.practicum.mymarket.model.CartLine;
import ru.yandex.practicum.mymarket.repository.CartRepository;
import ru.yandex.practicum.mymarket.repository.CartLineRepository;
import ru.yandex.practicum.mymarket.repository.ProductRepository;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CartService {
    private final CartRepository carts;
    private final CartLineRepository lines;
    private final ProductRepository products;

    public CartService(CartRepository carts, CartLineRepository lines, ProductRepository products) {
        this.carts = carts;
        this.lines = lines;
        this.products = products;
    }

    @Transactional
    public String create() {
        return carts.saveAndFlush(new Cart(UUID.randomUUID().toString())).getId();
    }

    public CartDto get(String cartId) {
        var items = lines.findByCartIdOrderByIdAsc(cartId).stream()
                .map(line -> ItemDto.of(line.getProduct(), line.getQuantity())).toList();
        long total = items.stream().mapToLong(item -> Math.multiplyExact(item.price(), item.count()))
                .reduce(0, Math::addExact);
        return new CartDto(items, total);
    }

    @Transactional
    public void change(String cartId, long productId, CartAction action) {
        Cart cart = carts.findForUpdate(cartId).orElseThrow(() -> new NotFoundException("Корзина не найдена"));
        var product = products.findById(productId).orElseThrow(() -> new NotFoundException("Товар не найден"));
        var existing = lines.findByCartIdAndProductId(cartId, productId);
        switch (action) {
            case PLUS -> {
                if (existing.isPresent()) {
                    existing.get().increase();
                } else {
                    lines.save(new CartLine(cart, product));
                }
            }
            case MINUS -> existing.ifPresent(line -> {
                if (line.getQuantity() == 1) {
                    lines.delete(line);
                } else {
                    line.decrease();
                }
            });
            case DELETE -> existing.ifPresent(lines::delete);
        }
    }
}
