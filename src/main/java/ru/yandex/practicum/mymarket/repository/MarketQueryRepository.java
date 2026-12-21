package ru.yandex.practicum.mymarket.repository;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import ru.yandex.practicum.mymarket.dto.ItemDto;
import ru.yandex.practicum.mymarket.service.SortMode;

@Repository
public class MarketQueryRepository {
    private final DatabaseClient database;

    public MarketQueryRepository(DatabaseClient database) {
        this.database = database;
    }

    public Flux<ItemDto> findPage(String cartId, String pattern, SortMode sort, long offset, int limit) {
        return database.sql("""
                SELECT p.id, p.title, p.description, p.image_path, p.price,
                       COALESCE(c.quantity, 0) AS quantity
                FROM products p
                LEFT JOIN cart_lines c ON c.product_id = p.id AND c.cart_id = :cartId
                WHERE LOWER(p.title) LIKE :pattern ESCAPE '\\'
                   OR LOWER(p.description) LIKE :pattern ESCAPE '\\'
                ORDER BY """ + " " + sort.orderBy() + " LIMIT :limit OFFSET :offset")
                .bind("cartId", cartId).bind("pattern", pattern)
                .bind("limit", limit).bind("offset", offset)
                .map((row, metadata) -> new ItemDto(row.get("id", Long.class),
                        row.get("title", String.class), row.get("description", String.class),
                        row.get("image_path", String.class), row.get("price", Long.class),
                        row.get("quantity", Integer.class)))
                .all();
    }

    public Flux<ItemDto> findCartItems(String cartId) {
        return database.sql("""
                SELECT p.id, p.title, p.description, p.image_path, p.price, c.quantity
                FROM cart_lines c JOIN products p ON p.id = c.product_id
                WHERE c.cart_id = :cartId ORDER BY c.id
                """).bind("cartId", cartId)
                .map((row, metadata) -> new ItemDto(row.get("id", Long.class),
                        row.get("title", String.class), row.get("description", String.class),
                        row.get("image_path", String.class), row.get("price", Long.class),
                        row.get("quantity", Integer.class)))
                .all();
    }
}
