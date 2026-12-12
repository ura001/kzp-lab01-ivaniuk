package ua.lpnu.kzp;

/**
 * Тип товару магазину техніки. Кожна константа знає підпис для звіту
 * і вміє створити потрібний підтип {@link Product}. Категорії з вхідних даних
 * відображаються на тип через {@link ProductCategory}, тому вибір підтипу
 * зосереджено в одному місці (під час створення), а обробка вже створених товарів
 * не розгалужується за типом.
 */
public enum ProductKind {

    /** Портативна техніка з акумулятором: ноутбуки, комп'ютери, мобільні пристрої. */
    LAPTOP("портативна техніка", Laptop::new),

    /** Периферія й аксесуари: миші, клавіатури, монітори та будь-яка інша категорія. */
    PERIPHERAL("периферія", Peripheral::new);

    private final String label;
    private final ProductFactory factory;

    /* Конструктор enum викликається JVM один раз для кожної фіксованої константи. */
    ProductKind(String label, ProductFactory factory) {
        this.label = label;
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
        return ProductCategory.fromLabel(category).kind();
    }

    /** Створює товар певного підтипу за п'ятьма значеннями рядка. */
    @FunctionalInterface
    private interface ProductFactory {
        Product create(String name, String category, double price, int warrantyMonths, int stock);
    }
}
