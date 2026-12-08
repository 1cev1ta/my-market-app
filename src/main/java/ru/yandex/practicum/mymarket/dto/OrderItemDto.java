package ru.yandex.practicum.mymarket.dto;

public record OrderItemDto(long id, String title, String imgPath, long price, int count) {
}
