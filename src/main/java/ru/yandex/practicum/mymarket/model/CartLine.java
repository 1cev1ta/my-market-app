package ru.yandex.practicum.mymarket.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("cart_lines")
public record CartLine(@Id Long id, String cartId, long productId, int quantity) {
    public CartLine {
        if (quantity < 1 || quantity > 999) {
            throw new IllegalArgumentException("Количество должно быть от 1 до 999");
        }
    }

    public CartLine increase() {
        return new CartLine(id, cartId, productId, Math.incrementExact(quantity));
    }

    public CartLine decrease() {
        return new CartLine(id, cartId, productId, quantity - 1);
    }
}
