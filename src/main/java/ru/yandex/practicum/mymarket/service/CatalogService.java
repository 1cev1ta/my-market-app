package ru.yandex.practicum.mymarket.service;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.yandex.practicum.mymarket.dto.CatalogPage;
import ru.yandex.practicum.mymarket.dto.ItemDto;
import ru.yandex.practicum.mymarket.dto.Paging;
import ru.yandex.practicum.mymarket.dto.ProductInput;
import ru.yandex.practicum.mymarket.model.Product;
import ru.yandex.practicum.mymarket.repository.CartLineRepository;
import ru.yandex.practicum.mymarket.repository.MarketQueryRepository;
import ru.yandex.practicum.mymarket.repository.ProductRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class CatalogService {
    private static final Set<Integer> PAGE_SIZES = Set.of(2, 5, 10, 20, 50, 100);
    private final ProductRepository products;
    private final CartLineRepository lines;
    private final MarketQueryRepository queries;
    private final Validator validator;
    private final TransactionalOperator transactions;

    public CatalogService(ProductRepository products, CartLineRepository lines, MarketQueryRepository queries,
                          Validator validator, TransactionalOperator transactions) {
        this.products = products;
        this.lines = lines;
        this.queries = queries;
        this.validator = validator;
        this.transactions = transactions;
    }

    public void validatePage(String search, int pageNumber, int pageSize) {
        if (pageNumber < 1 || !PAGE_SIZES.contains(pageSize)) {
            throw new InvalidPaginationException("Недопустимые параметры страницы");
        }
        if (((long) pageNumber - 1) * pageSize > Integer.MAX_VALUE) {
            throw new InvalidPaginationException("Смещение страницы превышает допустимый предел");
        }
        if (search == null || search.length() > 200) {
            throw new IllegalArgumentException("Поисковая строка должна содержать не более 200 символов");
        }
    }

    public Mono<CatalogPage> find(String cartId, String search, SortMode sort, int pageNumber, int pageSize) {
        return Mono.defer(() -> {
            validatePage(search, pageNumber, pageSize);
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            return queries.findPage(cartId, pattern, sort, ((long) pageNumber - 1) * pageSize, pageSize + 1)
                    .collectList().map(found -> toPage(found, pageNumber, pageSize));
        });
    }

    private CatalogPage toPage(List<ItemDto> found, int pageNumber, int pageSize) {
        List<List<ItemDto>> rows = new ArrayList<>();
        int size = Math.min(found.size(), pageSize);
        for (int start = 0; start < size; start += 3) {
            List<ItemDto> row = new ArrayList<>(found.subList(start, Math.min(start + 3, size)));
            while (row.size() < 3) {
                row.add(ItemDto.placeholder());
            }
            rows.add(List.copyOf(row));
        }
        return new CatalogPage(List.copyOf(rows),
                new Paging(pageSize, pageNumber, pageNumber > 1, found.size() > pageSize));
    }

    public Mono<ItemDto> get(String cartId, long id) {
        return products.findById(id).switchIfEmpty(Mono.error(new NotFoundException("Товар не найден")))
                .flatMap(product -> lines.findByCartIdAndProductId(cartId, id)
                        .map(line -> line.quantity()).defaultIfEmpty(0)
                        .map(count -> ItemDto.of(product, count)));
    }

    public Mono<Integer> importProducts(List<ProductInput> inputs) {
        return Mono.defer(() -> {
            if (inputs == null || inputs.isEmpty() || inputs.size() > 100) {
                return Mono.error(new IllegalArgumentException("Импорт должен содержать от 1 до 100 товаров"));
            }
            for (ProductInput input : inputs) {
                if (input == null) {
                    return Mono.error(new IllegalArgumentException("Товар не должен быть null"));
                }
                var violations = validator.validate(input);
                if (!violations.isEmpty()) {
                    return Mono.error(new ConstraintViolationException(violations));
                }
            }
            return Flux.fromIterable(inputs).concatMap(input -> products.save(new Product(null,
                            input.title().trim(), input.description().trim(), input.imgPath(), input.price())))
                    .then(Mono.just(inputs.size()));
        }).as(transactions::transactional);
    }
}
