package ru.yandex.practicum.mymarket.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id")
    private Cart cart;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "total_sum", nullable = false)
    private long totalSum;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OrderLine> items = new ArrayList<>();

    protected PurchaseOrder() {
    }

    public PurchaseOrder(Cart cart, List<CartLine> cartLines) {
        if (cartLines.isEmpty()) {
            throw new IllegalArgumentException("Корзина пуста");
        }
        this.cart = cart;
        this.createdAt = Instant.now();
        for (CartLine line : cartLines) {
            items.add(new OrderLine(this, line.getProduct(), line.getQuantity()));
            totalSum = Math.addExact(totalSum,
                    Math.multiplyExact(line.getProduct().getPrice(), line.getQuantity()));
        }
    }

    public Long getId() {
        return id;
    }

    public long getTotalSum() {
        return totalSum;
    }

    public List<OrderLine> getItems() {
        return List.copyOf(items);
    }
}
