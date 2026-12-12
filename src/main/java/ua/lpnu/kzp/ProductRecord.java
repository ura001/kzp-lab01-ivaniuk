package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Плоский запис товару для CSV-експорту (Варіант 10). Відрізняється від поліморфного {@link Product}
 * тим, що містить лише дані й анотації {@link CsvColumn}; валідацію моделі, розбір рядка CSV і відновлення
 * виконує сам клас. Порядок стовпців у файлі задає сортування імен полів:
 * {@code category, name, price, stock, warrantyMonths}.
 */
public final class ProductRecord {

    // Індекси полів у файлі: порядок визначає сортування Java-імен полів у CsvExporter.
    private static final int CATEGORY_INDEX = 0;
    private static final int NAME_INDEX = 1;
    private static final int PRICE_INDEX = 2;
    private static final int STOCK_INDEX = 3;
    private static final int WARRANTY_INDEX = 4;
    private static final int COLUMN_COUNT = 5;

    @CsvColumn("назва")
    private final String name;

    @CsvColumn("категорія")
    private final ProductCategory category;

    @CsvColumn("ціна")
    private final double price;

    @CsvColumn("гарантія")
    private final int warrantyMonths;

    @CsvColumn("залишок")
    private final int stock;

    /**
     * Створює перевірений запис товару.
     *
     * @param name назва товару (не порожня)
     * @param category категорія товару
     * @param price ціна: скінченна й не від'ємна
     * @param warrantyMonths гарантія в місяцях, не від'ємна
     * @param stock залишок на складі, не від'ємний
     * @throws IllegalArgumentException якщо значення порушують інваріанти
     */
    public ProductRecord(String name, ProductCategory category, double price, int warrantyMonths, int stock) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Назва товару не може бути порожньою");
        }
        if (category == null) {
            throw new IllegalArgumentException("Категорія не може бути null");
        }
        if (price < 0 || !Double.isFinite(price)) {
            throw new IllegalArgumentException("Ціна має бути скінченною і не від'ємною");
        }
        if (warrantyMonths < 0 || stock < 0) {
            throw new IllegalArgumentException("Гарантія і залишок не можуть бути від'ємними");
        }
        this.name = name;
        this.category = category;
        this.price = price;
        this.warrantyMonths = warrantyMonths;
        this.stock = stock;
    }

    /**
     * Створює запис із товару. Невідома категорія товару зберігається як {@link ProductCategory#OTHER}.
     *
     * @param product товар
     * @return плоский запис для експорту
     */
    public static ProductRecord from(Product product) {
        Objects.requireNonNull(product, "Товар не може бути null");
        return new ProductRecord(product.getName(), product.getCategoryType(), product.getPrice(),
                product.getWarrantyMonths(), product.getStock());
    }

    /**
     * Розбирає один CSV-рядок у порядку стовпців експорту.
     *
     * @param line рядок CSV без заголовка
     * @return відновлений запис
     * @throws DataStorageException якщо формат, число, категорія чи значення некоректні
     */
    public static ProductRecord fromCsv(String line) throws DataStorageException {
        return fromFields(CsvParser.parse(line));
    }

    /**
     * Створює запис із п'яти розібраних CSV-полів у порядку експорту:
     * категорія, назва, ціна, залишок, гарантія.
     *
     * @param fields значення полів
     * @return відновлений запис
     * @throws DataStorageException якщо кількість полів, число, категорія чи значення некоректні
     */
    public static ProductRecord fromFields(List<String> fields) throws DataStorageException {
        Objects.requireNonNull(fields, "Поля не можуть бути null");
        if (fields.size() != COLUMN_COUNT) {
            throw new DataStorageException(
                    "Очікується %d полів CSV, отримано %d".formatted(COLUMN_COUNT, fields.size()));
        }
        ProductCategory parsedCategory = parseCategory(fields.get(CATEGORY_INDEX));
        double parsedPrice = parseDouble(fields.get(PRICE_INDEX), "ціна");
        int parsedStock = parseInt(fields.get(STOCK_INDEX), "залишок");
        int parsedWarranty = parseInt(fields.get(WARRANTY_INDEX), "гарантія");
        try {
            return new ProductRecord(fields.get(NAME_INDEX), parsedCategory, parsedPrice, parsedWarranty,
                    parsedStock);
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException("Некоректні дані запису: " + exception.getMessage(), exception);
        }
    }

    /**
     * Читає весь CSV-файл (UTF-8) і відновлює записи. Файл має починатися з очікуваного заголовка;
     * файл із заголовком без записів дає порожній список, а повністю порожній файл є помилкою.
     *
     * @param path шлях до CSV-файла
     * @return незмінний список відновлених записів
     * @throws DataStorageException якщо файл неможливо прочитати або його вміст некоректний
     */
    public static List<ProductRecord> readAll(Path path) throws DataStorageException {
        Objects.requireNonNull(path, "Шлях не може бути null");
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося прочитати CSV: %s".formatted(path), exception);
        }
        List<List<String>> rows = CsvParser.parseDocument(text);
        if (rows.isEmpty()) {
            throw new DataStorageException("CSV-файл порожній: немає рядка заголовка");
        }
        List<String> expectedHeader = CsvExporter.header(ProductRecord.class);
        if (!rows.get(0).equals(expectedHeader)) {
            throw new DataStorageException("Заголовок CSV не збігається з очікуваним: " + expectedHeader);
        }
        List<ProductRecord> restored = new ArrayList<>();
        for (int index = 1; index < rows.size(); index++) {
            try {
                restored.add(fromFields(rows.get(index)));
            } catch (DataStorageException exception) {
                throw new DataStorageException(
                        "CSV-запис %d: %s".formatted(index, exception.getMessage()), exception);
            }
        }
        return List.copyOf(restored);
    }

    /**
     * Відновлює поліморфний товар із запису: підтип визначається категорією.
     *
     * @return товар підтипу {@link Laptop} або {@link Peripheral}
     */
    public Product toProduct() {
        return Product.of(name, category.label(), price, warrantyMonths, stock);
    }

    /** Повертає назву товару. */
    public String name() {
        return name;
    }

    /** Повертає категорію товару. */
    public ProductCategory category() {
        return category;
    }

    /** Повертає ціну товару. */
    public double price() {
        return price;
    }

    /** Повертає гарантію в місяцях. */
    public int warrantyMonths() {
        return warrantyMonths;
    }

    /** Повертає залишок на складі. */
    public int stock() {
        return stock;
    }

    /** Повертає ключ round-trip: назва та категорія. */
    public String key() {
        return name + " / " + category.name();
    }

    /** Порівнює записи за всіма полями. */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ProductRecord product)) {
            return false;
        }
        return Double.compare(price, product.price) == 0
                && warrantyMonths == product.warrantyMonths
                && stock == product.stock
                && category == product.category
                && name.equals(product.name);
    }

    /** Повертає хеш-код, узгоджений із {@link #equals(Object)}. */
    @Override
    public int hashCode() {
        return Objects.hash(name, category, price, warrantyMonths, stock);
    }

    /** Повертає текстове подання запису. */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (%s): %.2f грн, гарантія %d міс., запас %d шт.",
                name, category.label(), price, warrantyMonths, stock);
    }

    /* Розбирає категорію за назвою константи enum. */
    private static ProductCategory parseCategory(String value) throws DataStorageException {
        try {
            return ProductCategory.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException("Невідома категорія: " + value, exception);
        }
    }

    /* Розбирає дробове число. */
    private static double parseDouble(String value, String column) throws DataStorageException {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new DataStorageException("Некоректне число у стовпці «%s»: %s".formatted(column, value), exception);
        }
    }

    /* Розбирає ціле число. */
    private static int parseInt(String value, String column) throws DataStorageException {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new DataStorageException("Некоректне число у стовпці «%s»: %s".formatted(column, value), exception);
        }
    }
}
