package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Тести еквівалентності після ЛР №4: текст звіту ЛР №2 і ЛР №3 не змінився,
 * а підсумки, обчислені потоками, збігаються з результатами попередніх циклів.
 * Після ЛР №5 рядок вартості складу групується за категорією (зауваження до ЛР №4).
 */
class Lab04ReportTest {

    private static final double DELTA = 1e-9;

    private static final List<String> CONTROL_INPUT = List.of(
            "Ноутбук ASUS;Комп'ютери;35000.50;24;15",
            "Миша бездротова;Периферія;850.00;12;40",
            "Смартфон;Мобільні пристрої;18999.99;12;25",
            "Клавіатура;Периферія;-500.00;12;5",
            "Монітор AOC;Екрани;помилка;36;10");

    /** Точний текст звіту, який виводили ЛР №2 і ЛР №3 для контрольного файлу. */
    private static String previousReport() {
        return String.join("%n", List.of(
                "Коректних записів: 3",
                "Середня ціна: 18283.50 грн",
                "Найдовша гарантія: 24 міс.",
                "Загальна кількість товарів: 80 шт.",
                "Помилок: 2",
                "Рядок 4: Ціна має бути скінченною і не від'ємною",
                "Рядок 5: Числове поле має помилковий формат",
                "",
                "Загальна гарантійна вартість: 3432.78 грн",
                "Унікальних товарів: 3",
                "Розподіл за типами:",
                "  портативна техніка: 2 шт.",
                "  периферія: 1 шт.",
                "")).formatted();
    }

    private static String runReport(Path tempDir, List<String> lines) throws IOException {
        Path input = tempDir.resolve("input.csv");
        Path output = tempDir.resolve("report.txt");
        Files.write(input, lines, StandardCharsets.UTF_8);

        int exitCode = new StoreController().run(new CliOptions(input, output, false, false));

        assertEquals(0, exitCode);
        return Files.readString(output, StandardCharsets.UTF_8);
    }

    private static List<Product> sampleProducts() {
        return List.of(
                new Laptop("Ноутбук ASUS", "Комп'ютери", 35000.50, 24, 15),
                new Laptop("Смартфон", "Мобільні пристрої", 18999.99, 12, 25),
                new Peripheral("Миша бездротова", "Периферія", 850.00, 12, 40),
                new Peripheral("Монітор AOC", "Екрани", 7200.00, 36, 8));
    }

    @Test
    void previousReportTextIsUnchangedPrefix(@TempDir Path tempDir) throws IOException {
        String report = runReport(tempDir, CONTROL_INPUT);

        assertTrue(report.startsWith(previousReport()));
    }

    @Test
    void queryBlockIsAppendedAtTheEnd(@TempDir Path tempDir) throws IOException {
        String report = runReport(tempDir, CONTROL_INPUT);
        String expectedTail = String.join("%n", List.of(
                "",
                "Товарів у наявності: 3",
                "Назви в наявності: [Ноутбук ASUS, Миша бездротова, Смартфон]",
                "Вартість складу за категоріями: {Комп'ютери=525007.50, Мобільні пристрої=474999.75, Периферія=34000.00}",
                "Статистика ціни: кількість=3, мін=850.00, макс=35000.50, сума=54850.49, середня=18283.50",
                "Топ-5 за ціною: [Ноутбук ASUS, Смартфон, Миша бездротова]",
                "")).formatted();

        assertEquals(previousReport() + expectedTail, report);
    }

    @Test
    void emptyInputPrintsExplicitNoDataLines(@TempDir Path tempDir) throws IOException {
        String report = runReport(tempDir, List.of());

        assertTrue(report.contains("Товарів у наявності: 0"));
        assertTrue(report.contains("Назви в наявності: []"));
        assertTrue(report.contains("Вартість складу за категоріями: {}"));
        assertTrue(report.contains("Статистика ціни: немає даних"));
        assertTrue(report.contains("Топ-5 за ціною: []"));
    }

    @Test
    void summaryMatchesLegacyLoop() {
        List<Product> products = sampleProducts();

        double totalPrice = 0.0;
        int maxWarranty = 0;
        int totalStock = 0;
        for (Product product : products) {
            totalPrice += product.getPrice();
            maxWarranty = Math.max(maxWarranty, product.getWarrantyMonths());
            totalStock += product.getStock();
        }

        StoreSummary summary = new StoreController().calculateSummary(products);

        assertEquals(products.size(), summary.validCount());
        assertEquals(totalPrice / products.size(), summary.averagePrice(), DELTA);
        assertEquals(maxWarranty, summary.maxWarranty());
        assertEquals(totalStock, summary.totalStock());
    }

    @Test
    void emptySummaryKeepsLabTwoDefaults() {
        assertEquals(new StoreSummary(0, 0.0, 0, 0), new StoreController().calculateSummary(List.of()));
    }

    @Test
    void totalWarrantyCostMatchesLegacyLoop() {
        List<Product> products = sampleProducts();

        double legacyTotal = 0.0;
        for (Product product : products) {
            legacyTotal += product.warrantyCost();
        }

        assertEquals(legacyTotal, new StoreController().calculateTotalWarrantyCost(products), DELTA);
    }

    @Test
    void calculationsDoNotMutateInputList() {
        List<Product> products = new ArrayList<>(sampleProducts());
        List<Product> before = List.copyOf(products);
        StoreController controller = new StoreController();

        controller.calculateSummary(products);
        controller.calculateTotalWarrantyCost(products);

        assertEquals(before, products);
    }
}
