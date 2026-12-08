package ru.yandex.practicum.mymarket.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

@Entity
@Table(name = "carts")
public class Cart {
    @Id
    @Column(length = 36)
    private String id;

    protected Cart() {
    }

    public Cart(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
