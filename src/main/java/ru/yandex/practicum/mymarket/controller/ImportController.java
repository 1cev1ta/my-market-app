package ru.yandex.practicum.mymarket.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.mymarket.dto.ProductInput;
import ru.yandex.practicum.mymarket.service.CatalogService;

import java.util.List;
import java.util.Map;
import reactor.core.publisher.Mono;

@RestController
public class ImportController {
    private final CatalogService catalog;

    public ImportController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @PostMapping("/catalog/import")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Map<String, Integer>> importProducts(@RequestBody List<ProductInput> products) {
        return catalog.importProducts(products).map(count -> Map.of("imported", count));
    }
}
