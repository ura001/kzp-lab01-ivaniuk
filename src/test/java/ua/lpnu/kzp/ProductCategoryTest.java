package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Тести enum {@link ProductCategory}: підписи, відображення на тип і розпізнавання підпису.
 */
class ProductCategoryTest {

    @Test
    void constantsHaveLabelsAndKinds() {
        assertEquals("Комп'ютери", ProductCategory.COMPUTERS.label());
        assertEquals("Мобільні пристрої", ProductCategory.MOBILE.label());
        assertEquals("Периферія", ProductCategory.PERIPHERALS.label());
        assertEquals("Екрани", ProductCategory.SCREENS.label());
        assertSame(ProductKind.LAPTOP, ProductCategory.COMPUTERS.kind());
        assertSame(ProductKind.LAPTOP, ProductCategory.MOBILE.kind());
        assertSame(ProductKind.PERIPHERAL, ProductCategory.PERIPHERALS.kind());
        assertSame(ProductKind.PERIPHERAL, ProductCategory.SCREENS.kind());
        assertSame(ProductKind.PERIPHERAL, ProductCategory.OTHER.kind());
        assertEquals(5, ProductCategory.values().length);
    }

    @Test
    void labelLookupIgnoresCaseSpacesAndApostropheVariant() {
        assertSame(ProductCategory.COMPUTERS, ProductCategory.fromLabel("Комп'ютери"));
        assertSame(ProductCategory.COMPUTERS, ProductCategory.fromLabel("  КОМП'ЮТЕРИ "));
        assertSame(ProductCategory.COMPUTERS, ProductCategory.fromLabel("Комп\u2019ютери"));
        assertSame(ProductCategory.COMPUTERS, ProductCategory.fromLabel("Комп\u02BCютери"));
        assertSame(ProductCategory.SCREENS, ProductCategory.fromLabel("екрани"));
    }

    @Test
    void unknownEmptyAndMissingLabelsFallBackToOther() {
        assertSame(ProductCategory.OTHER, ProductCategory.fromLabel("Аксесуари"));
        assertSame(ProductCategory.OTHER, ProductCategory.fromLabel(""));
        assertSame(ProductCategory.OTHER, ProductCategory.fromLabel(null));
        assertSame(ProductCategory.OTHER, ProductCategory.fromLabel("Інша категорія"));
    }

    @Test
    void productKindIsDerivedFromCategoryInOnePlace() {
        for (ProductCategory category : ProductCategory.values()) {
            assertSame(category.kind(), ProductKind.fromCategory(category.label()));
        }
    }

    @Test
    void productExposesCategoryAsEnum() {
        assertSame(ProductCategory.MOBILE, new Laptop("Смартфон", "Мобільні пристрої", 1.0, 1, 1).getCategoryType());
        assertSame(ProductCategory.OTHER, new Peripheral("Флешка", "Аксесуари", 1.0, 1, 1).getCategoryType());
        // Текст категорії товару зберігається без змін.
        assertEquals("Аксесуари", new Peripheral("Флешка", "Аксесуари", 1.0, 1, 1).getCategory());
    }

    @Test
    void enumIsParsedByConstantName() {
        assertSame(ProductCategory.SCREENS, ProductCategory.valueOf("SCREENS"));
        assertThrows(IllegalArgumentException.class, () -> ProductCategory.valueOf("PHONES"));
    }
}
