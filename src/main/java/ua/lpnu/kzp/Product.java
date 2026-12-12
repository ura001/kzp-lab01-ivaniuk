package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;

/**
 * Спільний абстрактний тип товару магазину техніки (Варіант 10).
 * Містить поля та інваріанти, однакові для всіх підтипів, а відмінну поведінку —
 * обчислення гарантійної вартості — залишає підтипам.
 */
public abstract class Product {

    private final String name;
    private final String category;
    private final double price;
    private final WarrantyStock warrantyStock;
    private final ProductKind kind;

    /**
     * Створює товар після перевірки всіх спільних інваріантів.
     *
     * @param name назва товару
     * @param category категорія товару; має відповідати типу {@code kind}
     * @param price ціна товару в гривнях
     * @param warrantyMonths гарантія в місяцях
     * @param stock залишок на складі в штуках
     * @param kind тип товару, який задає підтип
     */
    protected Product(String name, String category, double price,
                      int warrantyMonths, int stock, ProductKind kind) {
        this(validateName(name), validateCategory(category), validatePrice(price),
                validateWarranty(warrantyMonths, stock), validateKind(category, kind), true);
    }

    /* Присвоює вже перевірений стан під час внутрішнього делегування. */
    private Product(String name, String category, double price,
                    WarrantyStock warrantyStock, ProductKind kind, boolean validated) {
        this.name = name;
        this.category = category;
        this.price = price;
        this.warrantyStock = warrantyStock;
        this.kind = kind;
    }

    /* Перевіряє назву товару. */
    private static String validateName(String name) {
        Objects.requireNonNull(name, "Назва товару не може бути null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Назва товару не може бути порожньою");
        }
        return name;
    }

    /* Перевіряє категорію товару. */
    private static String validateCategory(String category) {
        Objects.requireNonNull(category, "Категорія не може бути null");
        if (category.isBlank()) {
            throw new IllegalArgumentException("Категорія не може бути порожньою");
        }
        return category;
    }

    /* Перевіряє ціну товару. */
    private static double validatePrice(double price) {
        if (price < 0 || !Double.isFinite(price)) {
            throw new IllegalArgumentException("Ціна має бути скінченною і не від'ємною");
        }
        return price;
    }

    /* Створює перевірену пару гарантії та залишку; виклик конструктора record винесено зі
       списку аргументів this(...), щоб делегуючий конструктор містив лише статичні перевірки. */
    private static WarrantyStock validateWarranty(int warrantyMonths, int stock) {
        return new WarrantyStock(warrantyMonths, stock);
    }

    /* Перевіряє, що тип не null і відповідає категорії. */
    private static ProductKind validateKind(String category, ProductKind kind) {
        Objects.requireNonNull(kind, "Тип товару не може бути null");
        if (ProductKind.fromCategory(category) != kind) {
            throw new IllegalArgumentException(
                    "Категорія «%s» не відповідає типу товару %s".formatted(category, kind));
        }
        return kind;
    }

    /**
     * Створює товар потрібного підтипу за категорією. Це єдине місце, де підтип
     * обирається за даними; далі товари обробляються через спільний тип.
     *
     * @param name назва товару
     * @param category категорія товару
     * @param price ціна товару в гривнях
     * @param warrantyMonths гарантія в місяцях
     * @param stock залишок на складі в штуках
     * @return новий товар підтипу, що відповідає категорії
     * @throws IllegalArgumentException якщо значення порушують інваріанти
     */
    public static Product of(String name, String category, double price, int warrantyMonths, int stock) {
        return ProductKind.fromCategory(category).create(name, category, price, warrantyMonths, stock);
    }

    /**
     * Створює товар із CSV-рядка формату {@code назва;категорія;ціна;гарантія;залишок}.
     *
     * @param line рядок CSV
     * @return створений товар відповідного підтипу
     * @throws IllegalArgumentException якщо структура рядка, типи або інваріанти некоректні
     */
    public static Product fromCsv(String line) {
        Objects.requireNonNull(line, "Рядок не може бути null");
        String[] fields = line.split(";", -1);
        if (fields.length != 5) {
            throw new IllegalArgumentException("Очікується 5 полів, отримано " + fields.length);
        }

        try {
            String parsedName = fields[0].trim();
            String parsedCategory = fields[1].trim();
            double parsedPrice = Double.parseDouble(fields[2].trim());
            int parsedWarranty = Integer.parseInt(fields[3].trim());
            int parsedStock = Integer.parseInt(fields[4].trim());

            return of(parsedName, parsedCategory, parsedPrice, parsedWarranty, parsedStock);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Числове поле має помилковий формат", exception);
        }
    }

    /**
     * Обчислює вартість гарантійного обслуговування товару за весь гарантійний строк.
     * Кожен підтип має власне правило.
     *
     * @return гарантійна вартість у гривнях
     */
    public abstract double warrantyCost();

    /** Повертає назву товару. */
    public final String getName() {
        return name;
    }

    /** Повертає категорію товару. */
    public final String getCategory() {
        return category;
    }

    /** Повертає категорію товару як enum; невідомий текст категорії дає {@link ProductCategory#OTHER}. */
    public final ProductCategory getCategoryType() {
        return ProductCategory.fromLabel(category);
    }

    /** Повертає ціну товару. */
    public final double getPrice() {
        return price;
    }

    /** Повертає тривалість гарантії в місяцях. */
    public final int getWarrantyMonths() {
        return warrantyStock.warrantyMonths();
    }

    /** Повертає кількість одиниць товару на складі. */
    public final int getStock() {
        return warrantyStock.stock();
    }

    /** Повертає пару гарантії та залишку у вигляді record. */
    public final WarrantyStock getWarrantyStock() {
        return warrantyStock;
    }

    /** Повертає тип товару. */
    public final ProductKind getKind() {
        return kind;
    }

    /** Порівнює товари за підтипом і назвою; ціна, гарантія та залишок у рівності не беруть участі. */
    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Product product = (Product) other;
        return name.equals(product.name);
    }

    /** Повертає хеш-код, узгоджений із {@link #equals(Object)}. */
    @Override
    public final int hashCode() {
        return Objects.hash(getClass(), name);
    }

    /** Повертає форматоване текстове подання товару. */
    @Override
    public final String toString() {
        return String.format(Locale.ROOT,
                "%s (%s): %.2f грн, гарантія %d міс., запас %d шт.",
                name, category, price, getWarrantyMonths(), getStock());
    }
}
