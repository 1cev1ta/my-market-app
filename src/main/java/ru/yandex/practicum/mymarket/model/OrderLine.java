package ru.yandex.practicum.mymarket.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("order_lines")
public record OrderLine(@Id Long id, long orderId, long productId, String title,
                        String imagePath, long price, int quantity) {
}
