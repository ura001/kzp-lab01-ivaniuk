package ua.lpnu.kzp;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає поле, яке експортується як CSV-стовпець. Анотація лише описує заголовок:
 * експорт виконує {@link CsvExporter}, а порядок стовпців задає сортування імен полів.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CsvColumn {

    /**
     * Повертає заголовок CSV-стовпця.
     *
     * @return текст заголовка
     */
    String value();
}
