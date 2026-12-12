package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Типобезпечне сховище об'єктів у пам'яті. Параметр типу {@code T} задається під час створення,
 * тому {@code Repository<Product>} приймає лише товари, а {@code Repository<String>} — лише рядки.
 *
 * @param <T> тип записів сховища
 */
public final class Repository<T> {

    private final List<T> items = new ArrayList<>();

    /**
     * Створює порожнє сховище.
     */
    public Repository() {
        // Порожнє сховище
    }

    /**
     * Додає непорожній запис до сховища.
     *
     * @param item запис для додавання
     * @throws NullPointerException якщо запис дорівнює {@code null}
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "Запис не може бути null"));
    }

    /**
     * Повертає незмінний знімок усіх записів у порядку додавання.
     *
     * @return незмінна копія списку записів
     */
    public List<T> all() {
        return List.copyOf(items);
    }

    /**
     * Повертає записи, що задовольняють умову.
     *
     * @param condition умова відбору; може бути предикатом для {@code T} або його супертипу
     * @return новий незмінний список відібраних записів
     * @throws NullPointerException якщо умова дорівнює {@code null}
     */
    public List<T> find(Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "Умова не може бути null");
        return items.stream()
                .filter(condition)
                .toList();
    }
}
