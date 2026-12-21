package ru.yandex.practicum.mymarket.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CartLineTest {
    @Test
    void changesQuantityWithoutMutatingOriginal() {
        CartLine original = new CartLine(1L, "cart", 1, 1);
        assertEquals(2, original.increase().quantity());
        assertEquals(1, original.quantity());
        assertEquals(1, original.increase().decrease().quantity());
    }

    @Test
    void rejectsInvalidQuantity() {
        assertThrows(IllegalArgumentException.class, () -> new CartLine(null, "cart", 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new CartLine(null, "cart", 1, 1000));
        assertThrows(IllegalArgumentException.class, () -> new CartLine(null, "cart", 1, 999).increase());
    }
}
