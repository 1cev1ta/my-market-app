package ru.yandex.practicum.mymarket.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_lines")
public class OrderLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private PurchaseOrder order;
    @Column(name = "product_id", nullable = false)
    private long productId;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(name = "image_path", nullable = false, length = 255)
    private String imagePath;
    @Column(nullable = false)
    private long price;
    @Column(nullable = false)
    private int quantity;

    protected OrderLine() {
    }

    public OrderLine(PurchaseOrder order, Product product, int quantity) {
        this.order = order;
        this.productId = product.getId();
        this.title = product.getTitle();
        this.imagePath = product.getImagePath();
        this.price = product.getPrice();
        this.quantity = quantity;
    }

    public long getProductId() {
        return productId;
    }

    public String getTitle() {
        return title;
    }

    public long getPrice() {
        return price;
    }

    public String getImagePath() {
        return imagePath;
    }

    public int getQuantity() {
        return quantity;
    }
}
