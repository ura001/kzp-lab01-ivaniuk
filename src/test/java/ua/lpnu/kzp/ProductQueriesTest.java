package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Тести п'яти потокових запитів і Optional-пошуку з {@link ProductQueries}.
 *
 * <p>Набір даних містить дублікат назви («Миша бездротова»), товар із залишком 0 та 1
 * (межа фільтра), два товари з однаковою ціною (другий критерій компаратора) і сім записів
 * для перевірки усікання top-5.
 */
class ProductQueriesTest {

    private static final double DELTA = 0.0001;

    private final List<Product> products = List.of(
            new Laptop("Ноутбук ASUS", "Комп'ютери", 35000.50, 24, 15),
            new Laptop("Ноутбук Lenovo", "Комп'ютери", 35000.50, 24, 0),
            new Laptop("Смартфон", "Мобільні пристрої", 18999.99, 12, 25),
            new Peripheral("Миша бездротова", "Периферія", 850.00, 12, 40),
            new Peripheral("Клавіатура", "Периферія", 1250.00, 12, 1),
            new Peripheral("Монітор AOC", "Екрани", 7200.00, 36, 8),
            new Peripheral("Миша бездротова", "Периферія", 850.00, 12, 5));

    private static List<String> namesOf(List<Product> list) {
        return list.stream().map(Product::getName).toList();
    }

    @Test
    void filtersProductsWithPositiveStockKeepingBoundaryAndOrder() {
        List<Product> result = ProductQueries.inStock(products);

        assertEquals(6, result.size());
        // Залишок 0 відсікається, залишок 1 (межа) залишається, порядок початковий.
        assertEquals(List.of("Ноутбук ASUS", "Смартфон", "Миша бездротова",
                "Клавіатура", "Монітор AOC", "Миша бездротова"), namesOf(result));
    }

    @Test
    void mapsProductsToNamesKeepingDuplicates() {
        assertEquals(List.of("Ноутбук ASUS", "Ноутбук Lenovo", "Смартфон", "Миша бездротова",
                "Клавіатура", "Монітор AOC", "Миша бездротова"), ProductQueries.names(products));
    }

    @Test
    void groupsStockValueByCategory() {
        Map<ProductCategory, Double> byCategory = ProductQueries.stockValueByCategory(products);

        // 35000.50 * 15 (Ноутбук Lenovo має залишок 0).
        double computers = byCategory.get(ProductCategory.COMPUTERS);
        // 18999.99 * 25.
        double mobile = byCategory.get(ProductCategory.MOBILE);
        // 850 * 40 + 1250 * 1 + 850 * 5.
        double peripherals = byCategory.get(ProductCategory.PERIPHERALS);
        // 7200 * 8.
        double screens = byCategory.get(ProductCategory.SCREENS);

        assertEquals(525007.50, computers, DELTA);
        assertEquals(474999.75, mobile, DELTA);
        assertEquals(39500.00, peripherals, DELTA);
        assertEquals(57600.00, screens, DELTA);
        // Ключі йдуть у порядку констант enum; категорія без товарів відсутня.
        assertEquals(List.of(ProductCategory.COMPUTERS, ProductCategory.MOBILE,
                ProductCategory.PERIPHERALS, ProductCategory.SCREENS), List.copyOf(byCategory.keySet()));
    }

    @Test
    void unknownCategoryIsGroupedAsOther() {
        List<Product> withUnknown = List.of(
                new Peripheral("Флешка", "Аксесуари", 250.0, 12, 4),
                new Peripheral("Миша", "Периферія", 100.0, 12, 2));

        Map<ProductCategory, Double> byCategory = ProductQueries.stockValueByCategory(withUnknown);
        double other = byCategory.get(ProductCategory.OTHER);

        assertEquals(1000.0, other, DELTA);
        assertEquals(2, byCategory.size());
    }

    @Test
    void summarizesPrices() {
        DoubleSummaryStatistics statistics = ProductQueries.priceStatistics(products);

        assertEquals(7, statistics.getCount());
        assertEquals(850.0, statistics.getMin(), DELTA);
        assertEquals(35000.50, statistics.getMax(), DELTA);
        assertEquals(99150.99, statistics.getSum(), DELTA);
        assertEquals(99150.99 / 7, statistics.getAverage(), DELTA);
    }

    @Test
    void ordersTopByPriceDescendingThenByName() {
        // Рівні ціни 35000.50: за назвою «Ноутбук ASUS» стоїть перед «Ноутбук Lenovo».
        assertEquals(List.of("Ноутбук ASUS", "Ноутбук Lenovo", "Смартфон", "Монітор AOC", "Клавіатура"),
                namesOf(ProductQueries.topByPrice(products, ProductQueries.TOP_LIMIT)));
    }

    @Test
    void topLimitTruncatesAndHandlesZeroAndOversizedLimit() {
        assertEquals(6, ProductQueries.topByPrice(products, 6).size());
        assertEquals("Миша бездротова", ProductQueries.topByPrice(products, 6).get(5).getName());
        assertTrue(ProductQueries.topByPrice(products, 0).isEmpty());
        assertEquals(7, ProductQueries.topByPrice(products, 100).size());
    }

    @Test
    void rejectsNegativeLimit() {
        assertThrows(IllegalArgumentException.class, () -> ProductQueries.topByPrice(products, -1));
    }

    @Test
    void findsFirstProductWithGivenName() {
        Optional<Product> found = ProductQueries.findByName(products, "Смартфон");

        assertTrue(found.isPresent());
        assertEquals(18999.99, found.get().getPrice(), DELTA);
    }

    @Test
    void duplicateNameReturnsFirstRecordInOriginalOrder() {
        Product found = ProductQueries.findByName(products, "Миша бездротова").orElseThrow();

        assertEquals(40, found.getStock());
        assertSame(products.get(3), found);
    }

    @Test
    void missingNameGivesEmptyOptional() {
        assertTrue(ProductQueries.findByName(products, "Планшет").isEmpty());
        assertThrows(NullPointerException.class, () -> ProductQueries.findByName(products, null));
    }

    @Test
    void emptyInputGivesEmptyResultsEverywhere() {
        List<Product> empty = List.of();
        DoubleSummaryStatistics statistics = ProductQueries.priceStatistics(empty);

        assertTrue(ProductQueries.inStock(empty).isEmpty());
        assertTrue(ProductQueries.names(empty).isEmpty());
        assertTrue(ProductQueries.stockValueByCategory(empty).isEmpty());
        assertEquals(0, statistics.getCount());
        assertEquals(0.0, statistics.getSum(), DELTA);
        assertEquals(Double.POSITIVE_INFINITY, statistics.getMin(), 0.0);
        assertEquals(Double.NEGATIVE_INFINITY, statistics.getMax(), 0.0);
        assertTrue(ProductQueries.topByPrice(empty, ProductQueries.TOP_LIMIT).isEmpty());
        assertTrue(ProductQueries.findByName(empty, "Смартфон").isEmpty());
    }

    @Test
    void nullListIsRejected() {
        assertThrows(NullPointerException.class, () -> ProductQueries.inStock(null));
        assertThrows(NullPointerException.class, () -> ProductQueries.names(null));
        assertThrows(NullPointerException.class, () -> ProductQueries.stockValueByCategory(null));
        assertThrows(NullPointerException.class, () -> ProductQueries.priceStatistics(null));
        assertThrows(NullPointerException.class, () -> ProductQueries.topByPrice(null, 5));
        assertThrows(NullPointerException.class, () -> ProductQueries.findByName(null, "Смартфон"));
    }

    @Test
    void queriesDoNotMutateInputCollection() {
        List<Product> before = new ArrayList<>(products);

        ProductQueries.inStock(products);
        ProductQueries.names(products);
        ProductQueries.stockValueByCategory(products);
        ProductQueries.priceStatistics(products);
        ProductQueries.topByPrice(products, ProductQueries.TOP_LIMIT);
        ProductQueries.findByName(products, "Смартфон");

        assertEquals(before.size(), products.size());
        for (int i = 0; i < before.size(); i++) {
            assertSame(before.get(i), products.get(i));
        }
    }

    @Test
    void streamQueriesMatchLegacyLoops() {
        double legacyTotalPrice = 0.0;
        double legacyStockValue = 0.0;
        int legacyInStock = 0;
        for (Product product : products) {
            legacyTotalPrice += product.getPrice();
            legacyStockValue += product.getPrice() * product.getStock();
            if (product.getStock() > 0) {
                legacyInStock++;
            }
        }

        double streamStockValue = ProductQueries.stockValueByCategory(products).values().stream()
                .mapToDouble(Double::doubleValue)
                .sum();

        assertEquals(legacyTotalPrice, ProductQueries.priceStatistics(products).getSum(), 1e-9);
        assertEquals(legacyStockValue, streamStockValue, 1e-9);
        assertEquals(legacyInStock, ProductQueries.inStock(products).size());
    }
}
