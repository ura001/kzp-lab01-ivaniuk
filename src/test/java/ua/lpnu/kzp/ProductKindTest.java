package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Тести enum {@link ProductKind}: підписи, відображення категорій на типи та створення підтипів.
 */
class ProductKindTest {

    @Test
    void constantsHaveReportLabels() {
        assertEquals("портативна техніка", ProductKind.LAPTOP.label());
        assertEquals("периферія", ProductKind.PERIPHERAL.label());
        assertEquals(2, ProductKind.values().length);
    }

    @Test
    void knownCategoriesMapToKinds() {
        assertSame(ProductKind.LAPTOP, ProductKind.fromCategory("Комп'ютери"));
        assertSame(ProductKind.LAPTOP, ProductKind.fromCategory("Мобільні пристрої"));
        assertSame(ProductKind.PERIPHERAL, ProductKind.fromCategory("Периферія"));
        assertSame(ProductKind.PERIPHERAL, ProductKind.fromCategory("Екрани"));
    }

    @Test
    void categoryLookupIgnoresCaseSpacesAndApostropheVariant() {
        assertSame(ProductKind.LAPTOP, ProductKind.fromCategory("  КОМП'ЮТЕРИ  "));
        assertSame(ProductKind.LAPTOP, ProductKind.fromCategory("Комп\u2019ютери"));
        assertSame(ProductKind.LAPTOP, ProductKind.fromCategory("Комп\u02BCютери"));
    }

    @Test
    void unknownAndMissingCategoriesFallBackToPeripheral() {
        assertSame(ProductKind.PERIPHERAL, ProductKind.fromCategory("Невідома категорія"));
        assertSame(ProductKind.PERIPHERAL, ProductKind.fromCategory(""));
        assertSame(ProductKind.PERIPHERAL, ProductKind.fromCategory(null));
    }

    @Test
    void createBuildsSubtypeMatchingTheKind() {
        Product laptop = ProductKind.LAPTOP.create("Ноутбук", "Комп'ютери", 1000.0, 12, 1);
        Product mouse = ProductKind.PERIPHERAL.create("Миша", "Периферія", 100.0, 12, 1);

        assertEquals(Laptop.class, laptop.getClass());
        assertEquals(Peripheral.class, mouse.getClass());
        assertSame(ProductKind.LAPTOP, laptop.getKind());
        assertSame(ProductKind.PERIPHERAL, mouse.getKind());
        assertNotEquals(laptop.getClass(), mouse.getClass());
    }

    @Test
    void enumConstantsAreComparedByIdentity() {
        assertSame(ProductKind.LAPTOP, ProductKind.valueOf("LAPTOP"));
        assertThrows(IllegalArgumentException.class, () -> ProductKind.valueOf("PHONE"));
    }
}
