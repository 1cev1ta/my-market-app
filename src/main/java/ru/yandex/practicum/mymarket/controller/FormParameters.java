package ru.yandex.practicum.mymarket.controller;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

record FormParameters(MultiValueMap<String, String> values) {
    static Mono<FormParameters> read(ServerWebExchange exchange) {
        return exchange.getFormData().map(form -> {
            MultiValueMap<String, String> values = new LinkedMultiValueMap<>(exchange.getRequest().getQueryParams());
            values.putAll(form);
            return new FormParameters(values);
        });
    }

    String required(String name) {
        String value = values.getFirst(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Не задан параметр " + name);
        }
        return value;
    }

    String value(String name, String fallback) {
        String value = values.getFirst(name);
        return value == null ? fallback : value;
    }

    long id() {
        return Long.parseLong(required("id"));
    }
}
