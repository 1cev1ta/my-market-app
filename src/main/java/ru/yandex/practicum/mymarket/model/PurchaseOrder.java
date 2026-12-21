package ru.yandex.practicum.mymarket.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Table("purchase_orders")
public record PurchaseOrder(@Id Long id, String cartId, Instant createdAt, long totalSum) {
}
