package ua.lpnu.kzp;

import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Набір чистих потокових запитів до колекції товарів. Кожен метод повертає один зрозумілий
 * результат, не змінює вхідний список і не розгалужується за підтипом товару:
 * відмінну поведінку забезпечують підтипи {@link Product}.
 */
public final class ProductQueries {

    /** Кількість елементів у запиті top-N за домовленістю лабораторної роботи. */
    public static final int TOP_LIMIT = 5;

    /** Основний критерій — ціна за спаданням, другорядний — назва за зростанням. */
    private static final Comparator<Product> BY_PRICE_THEN_NAME = Comparator
            .comparingDouble(Product::getPrice)
            .reversed()
            .thenComparing(Product::getName);

    /* Забороняє створення екземплярів класу статичних запитів. */
    private ProductQueries() {
    }

    /**
     * Запит 1 (filter): повертає товари з додатним залишком у початковому порядку.
     *
     * @param products список товарів
     * @return новий незмінний список товарів, які є в наявності
     */
    public static List<Product> inStock(List<Product> products) {
        return streamOf(products)
                .filter(product -> product.getStock() > 0)
                .toList();
    }

    /**
     * Запит 2 (map): повертає назви товарів у початковому порядку.
     *
     * @param products список товарів
     * @return новий незмінний список назв
     */
    public static List<String> names(List<Product> products) {
        return streamOf(products)
                .map(Product::getName)
                .toList();
    }

    /**
     * Запит 3 (groupingBy): повертає вартість складу (ціна помножена на залишок)
     * за категорією товару. Ключі впорядковані за оголошенням констант {@link ProductCategory};
     * категорії без товарів у результат не потрапляють.
     *
     * @param products список товарів
     * @return карта «категорія → вартість складу в гривнях»
     */
    public static Map<ProductCategory, Double> stockValueByCategory(List<Product> products) {
        return streamOf(products)
                .collect(Collectors.groupingBy(
                        Product::getCategoryType,
                        () -> new EnumMap<>(ProductCategory.class),
                        Collectors.summingDouble(product -> product.getPrice() * product.getStock())));
    }

    /**
     * Запит 4 (summarizingDouble): повертає зведену статистику цін. Для порожнього списку
     * кількість і сума дорівнюють нулю, а мінімум і максимум — спеціальним значенням
     * {@link Double#POSITIVE_INFINITY} та {@link Double#NEGATIVE_INFINITY}.
     *
     * @param products список товарів
     * @return статистика цін
     */
    public static DoubleSummaryStatistics priceStatistics(List<Product> products) {
        return streamOf(products)
                .collect(Collectors.summarizingDouble(Product::getPrice));
    }

    /**
     * Запит 5 (sorted + limit): повертає перші {@code limit} найдорожчих товарів.
     * За однакової ціни товари впорядковуються за назвою. {@code limit = 0} дає порожній
     * результат, а завеликий {@code limit} повертає всі товари.
     *
     * @param products список товарів
     * @param limit кількість елементів результату
     * @return новий незмінний список товарів
     * @throws IllegalArgumentException якщо {@code limit} від'ємний
     */
    public static List<Product> topByPrice(List<Product> products, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("Ліміт не може бути від'ємним");
        }
        return streamOf(products)
                .sorted(BY_PRICE_THEN_NAME)
                .limit(limit)
                .toList();
    }

    /**
     * Пошук (findFirst): повертає перший товар із заданою назвою у початковому порядку.
     * Якщо є дублікати назви, повертається перший; якщо товару немає — порожній Optional.
     *
     * @param products список товарів
     * @param name назва для пошуку
     * @return знайдений товар або {@link Optional#empty()}
     */
    public static Optional<Product> findByName(List<Product> products, String name) {
        Objects.requireNonNull(name, "Назва не може бути null");
        return streamOf(products)
                .filter(product -> product.getName().equals(name))
                .findFirst();
    }

    /* Перевіряє список і повертає його як новий потік для окремого запиту. */
    private static Stream<Product> streamOf(List<Product> products) {
        return Objects.requireNonNull(products, "Список товарів не може бути null").stream();
    }
}
