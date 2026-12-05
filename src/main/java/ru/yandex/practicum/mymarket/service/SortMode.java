package ru.yandex.practicum.mymarket.service;

import org.springframework.data.domain.Sort;

public enum SortMode {
    NO, ALPHA, PRICE;

    public Sort sorting() {
        return switch (this) {
            case NO -> Sort.by("id");
            case ALPHA -> Sort.by("title").and(Sort.by("id"));
            case PRICE -> Sort.by("price").and(Sort.by("id"));
        };
    }
}
