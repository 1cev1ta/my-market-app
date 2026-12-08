package ru.yandex.practicum.mymarket.repository;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.DriverManager;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderImageMigrationTest {

    @Test
    void fillsImagePathsForExistingOrderLines() throws Exception {
        String url = "jdbc:h2:mem:migration-" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
        try (var connection = DriverManager.getConnection(url, "sa", "")) {
            Flyway.configure().dataSource(url, "sa", "").target("2").load().migrate();
            try (var statement = connection.createStatement()) {
                statement.executeUpdate("INSERT INTO carts (id) VALUES ('migration-cart')");
                statement.executeUpdate("INSERT INTO purchase_orders (id, cart_id, created_at, total_sum)"
                        + " VALUES (100, 'migration-cart', CURRENT_TIMESTAMP, 3500)");
                statement.executeUpdate("INSERT INTO order_lines (order_id, product_id, title, price, quantity)"
                        + " VALUES (100, 1, 'Existing product', 3500, 1)");
            }

            Flyway.configure().dataSource(url, "sa", "").load().migrate();

            try (var statement = connection.createStatement();
                 var result = statement.executeQuery("SELECT image_path FROM order_lines WHERE order_id = 100")) {
                assertTrue(result.next());
                assertEquals("images/backpack.svg", result.getString("image_path"));
            }
        }
    }
}
