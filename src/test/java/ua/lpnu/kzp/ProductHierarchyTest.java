package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Тести базового типу {@link Product}, підтипів {@link Laptop} і {@link Peripheral}
 * та поліморфного методу {@link Product#warrantyCost()}.
 */
class ProductHierarchyTest {

    private static final double DELTA = 0.0001;

    /** Мінімальний підтип для перевірки конструктора базового класу. */
    private static final class TestProduct extends Product {
        TestProduct(String name, String category, ProductKind kind) {
            super(name, category, 10.0, 1, 1, kind);
        }

        @Override
        public double warrantyCost() {
            return 0.0;
        }
    }

    @Test
    void subtypesAcceptValidFieldsAndExposeCommonState() {
        Product laptop = new Laptop("Ноутбук ASUS", "Комп'ютери", 35000.50, 24, 15);
        Product mouse = new Peripheral("Миша", "Периферія", 850.0, 12, 40);

        assertEquals("Ноутбук ASUS", laptop.getName());
        assertEquals("Комп'ютери", laptop.getCategory());
        assertEquals(35000.50, laptop.getPrice(), DELTA);
        assertEquals(new WarrantyStock(24, 15), laptop.getWarrantyStock());
        assertSame(ProductKind.LAPTOP, laptop.getKind());
        assertSame(ProductKind.PERIPHERAL, mouse.getKind());
        assertEquals(40, mouse.getStock());
    }

    @Test
    void baseTypeRejectsInvalidCommonStateForEverySubtype() {
        assertThrows(NullPointerException.class,
                () -> new Laptop(null, "Комп'ютери", 1.0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Laptop("  ", "Комп'ютери", 1.0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Laptop("Ноутбук", "Комп'ютери", -1.0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Laptop("Ноутбук", "Комп'ютери", Double.NaN, 1, 1));

        assertThrows(NullPointerException.class,
                () -> new Peripheral("Миша", null, 1.0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Peripheral("Миша", " ", 1.0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Peripheral("Миша", "Периферія", Double.POSITIVE_INFINITY, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Peripheral("Миша", "Периферія", 1.0, -1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Peripheral("Миша", "Периферія", 1.0, 1, -1));
    }

    @Test
    void baseTypeRejectsMissingKindAndCategoryOfAnotherKind() {
        assertThrows(NullPointerException.class,
                () -> new TestProduct("Товар", "Екрани", null));
        assertThrows(IllegalArgumentException.class,
                () -> new Laptop("Ноутбук", "Периферія", 1000.0, 12, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Peripheral("Миша", "Комп'ютери", 100.0, 12, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new TestProduct("Товар", "Мобільні пристрої", ProductKind.PERIPHERAL));
    }

    @Test
    void factoryChoosesSubtypeByCategory() {
        assertEquals(Laptop.class, Product.of("A", "Комп'ютери", 1.0, 1, 1).getClass());
        assertEquals(Laptop.class, Product.of("B", "Мобільні пристрої", 1.0, 1, 1).getClass());
        assertEquals(Peripheral.class, Product.of("C", "Периферія", 1.0, 1, 1).getClass());
        assertEquals(Peripheral.class, Product.of("D", "Екрани", 1.0, 1, 1).getClass());
        assertEquals(Peripheral.class, Product.of("E", "Щось інше", 1.0, 1, 1).getClass());
    }

    @Test
    void csvLineCreatesSubtypeThroughFactory() {
        Product phone = Product.fromCsv("Смартфон;Мобільні пристрої;18999.99;12;25");
        Product keyboard = Product.fromCsv("Клавіатура;Периферія;500.00;12;5");

        assertEquals(Laptop.class, phone.getClass());
        assertEquals(Peripheral.class, keyboard.getClass());
    }

    @Test
    void laptopWarrantyCostAddsBatteryReserveForEveryFullYear() {
        // 3 % від 35000.50 за 2 роки = 2100.03, плюс 2 x 250 = 500.
        assertEquals(2600.03, new Laptop("Ноутбук", "Комп'ютери", 35000.50, 24, 1).warrantyCost(), DELTA);
        // 3 % від 18999.99 за рік = 569.9997, плюс 250.
        assertEquals(819.9997, new Laptop("Смартфон", "Мобільні пристрої", 18999.99, 12, 1).warrantyCost(), DELTA);
        // Неповний рік не дає резерву акумулятора: 3 % від 1000 за півроку.
        assertEquals(15.0, new Laptop("Планшет", "Мобільні пристрої", 1000.0, 6, 1).warrantyCost(), DELTA);
    }

    @Test
    void peripheralWarrantyCostIsCappedByShareOfPrice() {
        assertEquals(12.75, new Peripheral("Миша", "Периферія", 850.0, 12, 1).warrantyCost(), DELTA);
        // 8 років дали б 12 % ціни, але стеля становить 10 %.
        assertEquals(100.0, new Peripheral("Монітор", "Екрани", 1000.0, 96, 1).warrantyCost(), DELTA);
    }

    @Test
    void zeroWarrantyCostsNothingForEverySubtype() {
        assertEquals(0.0, new Laptop("Ноутбук", "Комп'ютери", 1000.0, 0, 1).warrantyCost(), DELTA);
        assertEquals(0.0, new Peripheral("Миша", "Периферія", 1000.0, 0, 1).warrantyCost(), DELTA);
    }

    @Test
    void zeroPriceLeavesOnlyTheLaptopBatteryReserve() {
        assertEquals(500.0, new Laptop("Подарунок", "Комп'ютери", 0.0, 24, 1).warrantyCost(), DELTA);
        assertEquals(0.0, new Peripheral("Подарунок", "Периферія", 0.0, 24, 1).warrantyCost(), DELTA);
    }

    @Test
    void sameInputsGiveDifferentCostsThroughTheBaseType() {
        Product laptop = new Laptop("Пристрій А", "Комп'ютери", 1000.0, 24, 1);
        Product peripheral = new Peripheral("Пристрій Б", "Периферія", 1000.0, 24, 1);

        assertNotEquals(laptop.warrantyCost(), peripheral.warrantyCost());
    }

    @Test
    void mixedListIsProcessedWithoutTypeChecks() {
        List<Product> products = List.of(
                new Laptop("Ноутбук", "Комп'ютери", 35000.50, 24, 15),
                new Peripheral("Миша", "Периферія", 850.0, 12, 40));

        double total = 0.0;
        for (Product product : products) {
            total += product.warrantyCost();
        }

        assertEquals(2600.03 + 12.75, total, DELTA);
    }

    @Test
    void toStringKeepsLabTwoFormat() {
        Product product = new Peripheral("Миша", "Периферія", 1250.5, 12, 8);

        assertEquals("Миша (Периферія): 1250.50 грн, гарантія 12 міс., запас 8 шт.", product.toString());
    }
}
