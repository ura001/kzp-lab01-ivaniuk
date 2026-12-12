package ua.lpnu.kzp;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Універсальний експортер: записує поля, позначені {@link CsvColumn}, у UTF-8 CSV.
 * Експортер не знає жодного предметного класу, а читає поля, їхні заголовки та значення рефлексією.
 */
public final class CsvExporter {

    /* Забороняє створення екземплярів статичного exporter-а. */
    private CsvExporter() {
    }

    /**
     * Записує анотовані поля записів у UTF-8 CSV. Стовпці впорядковано за іменами Java-полів,
     * перший рядок містить заголовки з {@link CsvColumn}. Існуючий файл перезаписується повністю.
     *
     * @param <T> тип записів
     * @param path шлях до файла
     * @param type клас записів (потрібен, щоб побудувати заголовок навіть для порожнього списку)
     * @param records записи для експорту
     * @throws DataStorageException якщо поля неможливо прочитати або файл неможливо записати
     */
    public static <T> void write(Path path, Class<T> type, List<? extends T> records)
            throws DataStorageException {
        Objects.requireNonNull(path, "Шлях не може бути null");
        Objects.requireNonNull(type, "Тип не може бути null");
        Objects.requireNonNull(records, "Записи не можуть бути null");
        List<Field> fields = annotatedFields(type);

        // Заголовок і значення будуються з однакового детермінованого набору полів.
        String separator = System.lineSeparator();
        StringBuilder csv = new StringBuilder(header(fields)).append(separator);
        for (T item : records) {
            if (item == null) {
                throw new DataStorageException("Список записів містить null");
            }
            List<String> values = new ArrayList<>();
            for (Field field : fields) {
                try {
                    values.add(escape(field.get(item)));
                } catch (IllegalAccessException exception) {
                    throw new DataStorageException(
                            "Не вдалося прочитати поле %s".formatted(field.getName()), exception);
                }
            }
            csv.append(String.join(",", values)).append(separator);
        }
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, csv.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося записати CSV: %s".formatted(path), exception);
        }
    }

    /**
     * Повертає заголовки CSV-стовпців у порядку експорту (без екранування).
     *
     * @param type клас записів
     * @return список заголовків із {@link CsvColumn}
     * @throws DataStorageException якщо клас не має анотованих полів або доступ до них заборонено
     */
    public static List<String> header(Class<?> type) throws DataStorageException {
        Objects.requireNonNull(type, "Тип не може бути null");
        return annotatedFields(type).stream()
                .map(field -> field.getAnnotation(CsvColumn.class).value())
                .toList();
    }

    /* Будує екранований рядок заголовка з уже відібраних полів. */
    private static String header(List<Field> fields) {
        return fields.stream()
                .map(field -> escape(field.getAnnotation(CsvColumn.class).value()))
                .collect(Collectors.joining(","));
    }

    /* Повертає доступні анотовані поля, включно з успадкованими, у стабільному порядку за іменем поля. */
    private static List<Field> annotatedFields(Class<?> type) throws DataStorageException {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            fields.addAll(Arrays.stream(current.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(CsvColumn.class))
                    .toList());
        }
        if (fields.isEmpty()) {
            throw new DataStorageException("Клас %s не має полів із @CsvColumn".formatted(type.getName()));
        }
        fields.sort(Comparator.comparing(Field::getName));
        for (Field field : fields) {
            if (!field.trySetAccessible()) {
                throw new DataStorageException("Немає доступу до поля %s".formatted(field.getName()));
            }
        }
        return List.copyOf(fields);
    }

    /* Екранує значення за правилами CSV: поле з комою, лапкою чи перенесенням береться в лапки, лапки подвоюються. */
    private static String escape(Object value) {
        String text = String.valueOf(value == null ? "" : value);
        boolean quoted = text.contains(",") || text.contains("\"") || text.contains("\r") || text.contains("\n");
        return quoted ? "\"%s\"".formatted(text.replace("\"", "\"\"")) : text;
    }
}
