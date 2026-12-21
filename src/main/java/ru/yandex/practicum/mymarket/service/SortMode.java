package ru.yandex.practicum.mymarket.service;

public enum SortMode {
    NO("p.id"), ALPHA("p.title, p.id"), PRICE("p.price, p.id");

    private final String orderBy;

    SortMode(String orderBy) {
        this.orderBy = orderBy;
    }

    public String orderBy() {
        return orderBy;
    }
}
