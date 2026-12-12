package ua.lpnu.kzp;

import java.util.Locale;

/**
 * Категорія товару магазину техніки. Кожна категорія має підпис із вхідних даних
 * і належить до одного з типів {@link ProductKind}, який визначає підтип {@link Product}.
 * Значення {@link #OTHER} зберігає поведінку ЛР №2, де будь-яка непорожня категорія була допустимою.
 */
public enum ProductCategory {

    /** Комп'ютери та ноутбуки. */
    COMPUTERS("Комп'ютери", ProductKind.LAPTOP),

    /** Смартфони та інші мобільні пристрої. */
    MOBILE("Мобільні пристрої", ProductKind.LAPTOP),

    /** Миші, клавіатури та інша периферія. */
    PERIPHERALS("Периферія", ProductKind.PERIPHERAL),

    /** Монітори й екрани. */
    SCREENS("Екрани", ProductKind.PERIPHERAL),

    /** Будь-яка інша категорія, не передбачена переліком. */
    OTHER("Інша категорія", ProductKind.PERIPHERAL);

    private final String label;
    private final String key;
    private final ProductKind kind;

    /* Конструктор enum викликається JVM один раз для кожної фіксованої константи. */
    ProductCategory(String label, ProductKind kind) {
        this.label = label;
        this.key = normalize(label);
        this.kind = kind;
    }

    /**
     * Повертає підпис категорії для звіту та вхідних даних.
     *
     * @return підпис категорії українською мовою
     */
    public String label() {
        return label;
    }

    /**
     * Повертає тип товару, до якого належить категорія.
     *
     * @return тип товару
     */
    public ProductKind kind() {
        return kind;
    }

    /**
     * Визначає категорію за підписом без урахування регістру, зайвих пробілів
     * і варіанта апострофа. Невідомий підпис і {@code null} дають {@link #OTHER}.
     *
     * @param label підпис категорії з рядка CSV
     * @return відповідна категорія
     */
    public static ProductCategory fromLabel(String label) {
        if (label == null) {
            return OTHER;
        }
        String wanted = normalize(label);
        for (ProductCategory category : values()) {
            if (category.key.equals(wanted)) {
                return category;
            }
        }
        return OTHER;
    }

    /* Приводить підпис до порівнюваного вигляду. */
    private static String normalize(String text) {
        return text.trim()
                .replace('\u2019', '\'')
                .replace('\u02BC', '\'')
                .toLowerCase(Locale.ROOT);
    }
}
