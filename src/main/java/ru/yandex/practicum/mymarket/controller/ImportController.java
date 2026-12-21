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

@RestController
public class ImportController {
    private final CatalogService catalog;

    public ImportController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @PostMapping("/catalog/import")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Integer> importProducts(@RequestBody List<ProductInput> products) {
        return Map.of("imported", catalog.importProducts(products));
    }
}
