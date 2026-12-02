package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Тести узгодженості {@code equals}/{@code hashCode}: рівність визначають підтип і назва.
 */
class ProductEqualityTest {

    @Test
    void equalProductsHaveSameHashCode() {
        Product first = new Laptop("Ноутбук ASUS", "Комп'ютери", 35000.50, 24, 15);
        Product second = new Laptop("Ноутбук ASUS", "Комп'ютери", 35000.50, 24, 15);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void hashSetKeepsOneEntryForLogicallyEqualProducts() {
        Set<Product> products = new HashSet<>();
        products.add(new Laptop("Ноутбук ASUS", "Комп'ютери", 35000.50, 24, 15));
        products.add(new Laptop("Ноутбук ASUS", "Комп'ютери", 35000.50, 24, 15));

        assertEquals(1, products.size());
    }

    @Test
    void differentSubtypesWithSameNameAreNotEqual() {
        Product laptop = new Laptop("Pro", "Комп'ютери", 1000.0, 12, 1);
        Product peripheral = new Peripheral("Pro", "Периферія", 1000.0, 12, 1);
        Set<Product> products = new HashSet<>();
        products.add(laptop);
        products.add(peripheral);

        assertNotEquals(laptop, peripheral);
        assertNotEquals(peripheral, laptop);
        assertEquals(2, products.size());
    }

    @Test
    void differentNamesAreNotEqual() {
        assertNotEquals(new Peripheral("Миша А", "Периферія", 100.0, 12, 1),
                new Peripheral("Миша Б", "Периферія", 100.0, 12, 1));
    }

    @Test
    void equalityIgnoresPriceWarrantyAndStock() {
        Product cheap = new Peripheral("Миша", "Периферія", 100.0, 6, 1);
        Product expensive = new Peripheral("Миша", "Периферія", 900.0, 36, 50);

        assertEquals(cheap, expensive);
        assertEquals(cheap.hashCode(), expensive.hashCode());
    }

    @Test
    void equalsFollowsTheGeneralContract() {
        Product product = new Laptop("Ноутбук", "Комп'ютери", 1000.0, 12, 1);
        Product same = new Laptop("Ноутбук", "Комп'ютери", 1000.0, 12, 1);

        assertTrue(product.equals(product));
        assertTrue(product.equals(same));
        assertTrue(same.equals(product));
        assertFalse(product.equals(null));
        assertFalse(product.equals("Ноутбук"));
    }

    @Test
    void productCanBeUsedAsHashMapKey() {
        Map<Product, Integer> sold = new HashMap<>();
        sold.put(new Peripheral("Миша", "Периферія", 850.0, 12, 40), 3);

        assertEquals(3, sold.get(new Peripheral("Миша", "Периферія", 1.0, 1, 1)));
        assertNull(sold.get(new Laptop("Миша", "Комп'ютери", 1.0, 1, 1)));
    }
}
