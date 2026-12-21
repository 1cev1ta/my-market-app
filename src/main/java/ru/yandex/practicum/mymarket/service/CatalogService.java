package ru.yandex.practicum.mymarket.service;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.mymarket.dto.CatalogPage;
import ru.yandex.practicum.mymarket.dto.ItemDto;
import ru.yandex.practicum.mymarket.dto.Paging;
import ru.yandex.practicum.mymarket.dto.ProductInput;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.repository.CartLineRepository;
import ru.yandex.practicum.mymarket.repository.ProductRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private static final Set<Integer> PAGE_SIZES = Set.of(2, 5, 10, 20, 50, 100);
    private final ProductRepository products;
    private final CartLineRepository lines;
    private final Validator validator;

    public CatalogService(ProductRepository products, CartLineRepository lines, Validator validator) {
        this.products = products;
        this.lines = lines;
        this.validator = validator;
    }

    public CatalogPage find(String cartId, String search, SortMode sort, int pageNumber, int pageSize) {
        if (pageNumber < 1 || !PAGE_SIZES.contains(pageSize)) {
            throw new InvalidPaginationException("Недопустимые параметры страницы");
        }
        long offset = ((long) pageNumber - 1) * pageSize;
        if (offset > Integer.MAX_VALUE) {
            throw new InvalidPaginationException("Смещение страницы превышает допустимый предел JPA");
        }
        if (search.length() > 200) {
            throw new IllegalArgumentException("Поисковая строка длиннее 200 символов");
        }
        String pattern = "%" + search.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        Specification<Product> filter = (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(root.get("description")), pattern, '\\'));
        var page = products.findAll(filter, PageRequest.of(pageNumber - 1, pageSize, sort.sorting()));
        var quantities = lines.findByCartIdOrderByIdAsc(cartId).stream()
                .collect(Collectors.toMap(line -> line.getProduct().getId(), line -> line.getQuantity()));
        List<List<ItemDto>> rows = new ArrayList<>();
        List<ItemDto> row = new ArrayList<>();
        for (Product product : page) {
            row.add(ItemDto.of(product, quantities.getOrDefault(product.getId(), 0)));
            if (row.size() == 3) {
                rows.add(List.copyOf(row));
                row.clear();
            }
        }
        if (!row.isEmpty()) {
            while (row.size() < 3) {
                row.add(ItemDto.placeholder());
            }
            rows.add(List.copyOf(row));
        }
        return new CatalogPage(List.copyOf(rows), new Paging(pageSize, pageNumber, pageNumber > 1, page.hasNext()));
    }

    public ItemDto get(String cartId, long id) {
        Product product = products.findById(id).orElseThrow(() -> new NotFoundException("Товар не найден"));
        int count = lines.findByCartIdAndProductId(cartId, id).map(line -> line.getQuantity()).orElse(0);
        return ItemDto.of(product, count);
    }

    @Transactional
    public int importProducts(List<ProductInput> inputs) {
        if (inputs == null || inputs.isEmpty() || inputs.size() > 100) {
            throw new IllegalArgumentException("Импорт должен содержать от 1 до 100 товаров");
        }
        for (ProductInput input : inputs) {
            if (input == null) {
                throw new IllegalArgumentException("Товар не должен быть null");
            }
            var violations = validator.validate(input);
            if (!violations.isEmpty()) {
                throw new ConstraintViolationException(violations);
            }
        }
        products.saveAll(inputs.stream().map(input -> new Product(input.title().trim(),
                input.description().trim(), input.imgPath(), input.price())).toList());
        return inputs.size();
    }
}
