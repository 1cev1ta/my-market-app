package ru.yandex.practicum.mymarket.dto;

import ru.yandex.practicum.mymarket.model.Product;

public record ItemDto(long id, String title, String description, String imgPath, long price, int count) {
    public static ItemDto of(Product product, int count) {
        return new ItemDto(product.getId(), product.getTitle(), product.getDescription(),
                product.getImagePath(), product.getPrice(), count);
    }

    public static ItemDto placeholder() {
        return new ItemDto(-1, "", "", "", 0, 0);
    }
}
