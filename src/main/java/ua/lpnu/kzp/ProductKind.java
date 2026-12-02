package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Set;

/**
 * Тип товару магазину техніки. Кожна константа знає підпис для звіту,
 * категорії з вхідних даних, які їй відповідають, і вміє створити потрібний підтип
 * {@link Product}. Завдяки цьому вибір підтипу зосереджено в одному місці
 * (під час створення), а обробка вже створених товарів не розгалужується за типом.
 */
public enum ProductKind {

    /** Портативна техніка з акумулятором: ноутбуки, комп'ютери, мобільні пристрої. */
    LAPTOP("портативна техніка", Set.of("комп'ютери", "мобільні пристрої"), Laptop::new),

    /** Периферія й аксесуари: миші, клавіатури, монітори та будь-яка інша категорія. */
    PERIPHERAL("периферія", Set.of("периферія", "екрани"), Peripheral::new);

    /** Тип за замовчуванням: зберігає поведінку ЛР №2, де підходила будь-яка непорожня категорія. */
    private static final ProductKind DEFAULT_KIND = PERIPHERAL;

    private final String label;
    private final Set<String> categories;
    private final ProductFactory factory;

    /* Конструктор enum викликається JVM один раз для кожної фіксованої константи. */
    ProductKind(String label, Set<String> categories, ProductFactory factory) {
        this.label = label;
        this.categories = categories;
        this.factory = factory;
    }

    /**
     * Повертає текстове подання типу для звіту.
     *
     * @return підпис типу українською мовою
     */
    public String label() {
        return label;
    }

    /**
     * Створює товар підтипу, що відповідає цій константі.
     *
     * @param name назва товару
     * @param category категорія товару з вхідних даних
     * @param price ціна в гривнях
     * @param warrantyMonths гарантія в місяцях
     * @param stock залишок на складі
     * @return новий товар потрібного підтипу
     */
    public Product create(String name, String category, double price, int warrantyMonths, int stock) {
        return factory.create(name, category, price, warrantyMonths, stock);
    }

    /**
     * Визначає тип за категорією з вхідних даних без урахування регістру,
     * зайвих пробілів і варіанта апострофа. Невідома категорія та {@code null}
     * належать до типу {@link #PERIPHERAL}; саму категорію перевіряє конструктор {@link Product}.
     *
     * @param category категорія з рядка CSV
     * @return відповідний тип товару
     */
    public static ProductKind fromCategory(String category) {
        if (category == null) {
            return DEFAULT_KIND;
        }
        String key = category.trim()
                .replace('\u2019', '\'')
                .replace('\u02BC', '\'')
                .toLowerCase(Locale.ROOT);
        for (ProductKind kind : values()) {
            if (kind.categories.contains(key)) {
                return kind;
            }
        }
        return DEFAULT_KIND;
    }

    /** Створює товар певного підтипу за п'ятьма значеннями рядка. */
    @FunctionalInterface
    private interface ProductFactory {
        Product create(String name, String category, double price, int warrantyMonths, int stock);
    }
}
