package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.DoubleSummaryStatistics;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Контролер обробки даних магазину техніки: координує читання CSV,
 * створення об'єктів {@link Product}, підрахунок {@link StoreSummary} та формування звіту.
 */
public final class StoreController {

    /**
     * Створює екземпляр контролера.
     */
    public StoreController() {
        // Стандартний конструктор
    }

    /**
     * Виконує повний цикл обробки за заданими параметрами командного рядка.
     *
     * @param options параметри запуску
     * @return код завершення ({@code 0} — успіх, {@code 1} — помилка вводу-виводу або файлу)
     */
    public int run(CliOptions options) {
        Objects.requireNonNull(options, "Параметри запуску не можуть бути null");

        if (options.showHelp()) {
            printHelp();
            return 0;
        }

        if (options.showVersion()) {
            System.out.printf(Locale.ROOT, "Версія: %s%n", BuildInfo.version());
            return 0;
        }

        if (!Files.exists(options.inputPath())) {
            System.err.printf(Locale.ROOT, "Помилка: вхідний файл не знайдено: %s%n", options.inputPath());
            return 1;
        }

        List<String> lines;
        try {
            lines = Files.readAllLines(options.inputPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.printf(Locale.ROOT, "Помилка читання файлу: %s%n", e.getMessage());
            return 1;
        }

        Repository<Product> repository = new Repository<>();
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String rawLine = lines.get(i);
            if (rawLine.trim().isEmpty()) {
                continue;
            }
            try {
                repository.add(Product.fromCsv(rawLine));
            } catch (IllegalArgumentException e) {
                errors.add("Рядок %d: %s".formatted(i + 1, e.getMessage()));
            }
        }

        List<Product> products = repository.all();
        StoreSummary summary = calculateSummary(products);
        String report = formatReport(summary, errors, products);
        System.out.print(report);

        try {
            Path parent = options.outputPath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(options.outputPath(), report, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.printf(Locale.ROOT, "Помилка запису звіту: %s%n", e.getMessage());
            return 1;
        }

        if (options.exportPath() != null) {
            return exportProducts(options.exportPath(), products);
        }
        return 0;
    }

    /* Експортує товари в CSV, читає файл назад і повідомляє, чи збігаються відновлені записи з початковими. */
    private int exportProducts(Path path, List<Product> products) {
        List<ProductRecord> records = products.stream()
                .map(ProductRecord::from)
                .toList();
        try {
            CsvExporter.write(path, ProductRecord.class, records);
            List<ProductRecord> restored = ProductRecord.readAll(path);
            boolean same = records.equals(restored);
            System.out.printf(Locale.ROOT, "CSV експортовано: %d записів, %s%n", records.size(), path);
            System.out.printf(Locale.ROOT, "Round-trip: %s%n", same);
            return same ? 0 : 1;
        } catch (DataStorageException e) {
            System.err.printf(Locale.ROOT, "Помилка експорту CSV: %s%n", e.getMessage());
            if (e.getCause() != null) {
                System.err.printf(Locale.ROOT, "Причина: %s%n", e.getCause());
            }
            return 1;
        }
    }

    /**
     * Обчислює підсумкові показники за списком коректних товарів.
     *
     * @param products список об'єктів {@link Product}
     * @return об'єкт {@link StoreSummary}
     */
    public StoreSummary calculateSummary(List<Product> products) {
        Objects.requireNonNull(products, "Список товарів не може бути null");

        int validCount = products.size();
        double averagePrice = products.stream()
                .mapToDouble(Product::getPrice)
                .average()
                .orElse(0.0);
        int maxWarranty = products.stream()
                .mapToInt(Product::getWarrantyMonths)
                .max()
                .orElse(0);
        int totalStock = products.stream()
                .mapToInt(Product::getStock)
                .sum();

        return new StoreSummary(validCount, averagePrice, maxWarranty, totalStock);
    }

    /**
     * Обчислює сумарну гарантійну вартість усіх товарів. Для кожного товару
     * викликається {@link Product#warrantyCost()}, а конкретний підтип визначає
     * середовище виконання, тому тут немає перевірок типу.
     *
     * @param products список товарів різних підтипів
     * @return сума гарантійної вартості в гривнях
     */
    public double calculateTotalWarrantyCost(List<Product> products) {
        Objects.requireNonNull(products, "Список товарів не може бути null");
        return products.stream()
                .mapToDouble(Product::warrantyCost)
                .sum();
    }

    private String formatReport(StoreSummary summary, List<String> errors, List<Product> products) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, "Коректних записів: %d%n", summary.validCount()));
        sb.append(String.format(Locale.ROOT, "Середня ціна: %.2f грн%n", summary.averagePrice()));
        sb.append(String.format(Locale.ROOT, "Найдовша гарантія: %d міс.%n", summary.maxWarranty()));
        sb.append(String.format(Locale.ROOT, "Загальна кількість товарів: %d шт.%n", summary.totalStock()));
        sb.append(String.format(Locale.ROOT, "Помилок: %d%n", errors.size()));
        for (String error : errors) {
            sb.append(String.format(Locale.ROOT, "%s%n", error));
        }
        appendWarrantySection(sb, products);
        appendQuerySection(sb, products);
        return sb.toString();
    }

    /* Дописує блок ЛР №3 після блоку ЛР №2, щоб попередній текст звіту не змінився. */
    private void appendWarrantySection(StringBuilder sb, List<Product> products) {
        sb.append(String.format(Locale.ROOT, "%n"));
        sb.append(String.format(Locale.ROOT, "Загальна гарантійна вартість: %.2f грн%n",
                calculateTotalWarrantyCost(products)));
        sb.append(String.format(Locale.ROOT, "Унікальних товарів: %d%n", new HashSet<>(products).size()));
        sb.append(String.format(Locale.ROOT, "Розподіл за типами:%n"));

        Map<ProductKind, Long> counts = products.stream()
                .collect(Collectors.groupingBy(
                        Product::getKind,
                        () -> new EnumMap<>(ProductKind.class),
                        Collectors.counting()));
        sb.append(Arrays.stream(ProductKind.values())
                .map(kind -> String.format(Locale.ROOT, "  %s: %d шт.%n",
                        kind.label(), counts.getOrDefault(kind, 0L)))
                .collect(Collectors.joining()));
    }

    /* Дописує блок ЛР №4 із результатами потокових запитів після блоку ЛР №3. */
    private void appendQuerySection(StringBuilder sb, List<Product> products) {
        sb.append(String.format(Locale.ROOT, "%n"));

        List<Product> available = ProductQueries.inStock(products);
        sb.append(String.format(Locale.ROOT, "Товарів у наявності: %d%n", available.size()));
        sb.append(String.format(Locale.ROOT, "Назви в наявності: %s%n", ProductQueries.names(available)));

        String stockValue = ProductQueries.stockValueByCategory(products).entrySet().stream()
                .map(entry -> String.format(Locale.ROOT, "%s=%.2f", entry.getKey().label(), entry.getValue()))
                .collect(Collectors.joining(", ", "{", "}"));
        sb.append(String.format(Locale.ROOT, "Вартість складу за категоріями: %s%n", stockValue));

        DoubleSummaryStatistics prices = ProductQueries.priceStatistics(products);
        if (prices.getCount() == 0) {
            sb.append(String.format(Locale.ROOT, "Статистика ціни: немає даних%n"));
        } else {
            sb.append(String.format(Locale.ROOT,
                    "Статистика ціни: кількість=%d, мін=%.2f, макс=%.2f, сума=%.2f, середня=%.2f%n",
                    prices.getCount(), prices.getMin(), prices.getMax(), prices.getSum(), prices.getAverage()));
        }

        List<String> top = ProductQueries.topByPrice(products, ProductQueries.TOP_LIMIT).stream()
                .map(Product::getName)
                .toList();
        sb.append(String.format(Locale.ROOT, "Топ-%d за ціною: %s%n", ProductQueries.TOP_LIMIT, top));
    }

    private void printHelp() {
        System.out.printf(Locale.ROOT,
                "Використання: java -jar app.jar [--help] [--version] [--input <файл>] [--output <файл>] [--export <CSV-файл>]%n");
    }
}