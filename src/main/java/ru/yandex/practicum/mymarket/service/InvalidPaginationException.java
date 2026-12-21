package ru.yandex.practicum.mymarket.service;

public class InvalidPaginationException extends IllegalArgumentException {
    public InvalidPaginationException(String message) {
        super(message);
    }
}
