package ru.yandex.practicum.mymarket.model;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CartLineTest {
    @Test
    void startsWithOneUnitAndChangesQuantity() {
        var line = line();
        assertEquals(1, line.getQuantity());
        line.increase();
        assertEquals(2, line.getQuantity());
        line.decrease();
        assertEquals(1, line.getQuantity());
    }

    @Test
    void rejectsOverflowAndZeroQuantity() {
        var line = line();
        assertThrows(IllegalStateException.class, line::decrease);
        for (int i = 1; i < 999; i++) {
            line.increase();
        }
        assertThrows(IllegalArgumentException.class, line::increase);
        assertEquals(999, line.getQuantity());
    }

    @Test
    void rejectsEmptyOrder() {
        assertThrows(IllegalArgumentException.class, () -> new PurchaseOrder(new Cart("cart"), List.of()));
    }

    private CartLine line() {
        return new CartLine(new Cart("cart"), new Product("Товар", "Описание", "images/mug.svg", 100));
    }
}
