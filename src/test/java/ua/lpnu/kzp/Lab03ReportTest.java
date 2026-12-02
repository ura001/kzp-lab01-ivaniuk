package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Тести звіту після ЛР №3: старі показники не змінилися, новий блок дописано в кінець.
 */
class Lab03ReportTest {

    private static final List<String> CONTROL_INPUT = List.of(
            "Ноутбук ASUS;Комп'ютери;35000.50;24;15",
            "Миша бездротова;Периферія;850.00;12;40",
            "Смартфон;Мобільні пристрої;18999.99;12;25",
            "Клавіатура;Периферія;-500.00;12;5",
            "Монітор AOC;Екрани;помилка;36;10");

    /** Точний текст звіту з ЛР №2 для контрольного вхідного файлу. */
    private static String labTwoReport() {
        return String.join("%n", List.of(
                "Коректних записів: 3",
                "Середня ціна: 18283.50 грн",
                "Найдовша гарантія: 24 міс.",
                "Загальна кількість товарів: 80 шт.",
                "Помилок: 2",
                "Рядок 4: Ціна має бути скінченною і не від'ємною",
                "Рядок 5: Числове поле має помилковий формат",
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

    @Test
    void reportStartsWithUnchangedLabTwoText(@TempDir Path tempDir) throws IOException {
        String report = runReport(tempDir, CONTROL_INPUT);

        assertTrue(report.startsWith(labTwoReport()));
    }

    @Test
    void reportEndsWithWarrantySection(@TempDir Path tempDir) throws IOException {
        String report = runReport(tempDir, CONTROL_INPUT);

        assertTrue(report.contains("Загальна гарантійна вартість: 3432.78 грн"));
        assertTrue(report.contains("Унікальних товарів: 3"));
        assertTrue(report.contains("портативна техніка: 2 шт."));
        assertTrue(report.contains("периферія: 1 шт."));
        assertTrue(report.indexOf("Помилок: 2") < report.indexOf("Загальна гарантійна вартість"));
    }

    @Test
    void duplicatesAreCountedInLabTwoTotalsButOnceAsUnique(@TempDir Path tempDir) throws IOException {
        String report = runReport(tempDir, List.of(
                "Ноутбук ASUS;Комп'ютери;35000.50;24;15",
                "Ноутбук ASUS;Комп'ютери;35000.50;24;15",
                "Миша;Периферія;850.00;12;40"));

        assertTrue(report.contains("Коректних записів: 3"));
        assertTrue(report.contains("Унікальних товарів: 2"));
        assertTrue(report.contains("портативна техніка: 2 шт."));
    }

    @Test
    void emptyInputGivesZeroWarrantySection(@TempDir Path tempDir) throws IOException {
        String report = runReport(tempDir, List.of());

        assertTrue(report.contains("Коректних записів: 0"));
        assertTrue(report.contains("Загальна гарантійна вартість: 0.00 грн"));
        assertTrue(report.contains("Унікальних товарів: 0"));
        assertTrue(report.contains("портативна техніка: 0 шт."));
        assertTrue(report.contains("периферія: 0 шт."));
    }

    @Test
    void controllerSumsWarrantyCostPolymorphically() {
        StoreController controller = new StoreController();
        List<Product> products = List.of(
                new Laptop("Ноутбук", "Комп'ютери", 35000.50, 24, 15),
                new Peripheral("Миша", "Периферія", 850.0, 12, 40));

        assertEquals(2612.78, controller.calculateTotalWarrantyCost(products), 0.0001);
        assertEquals(0.0, controller.calculateTotalWarrantyCost(List.of()), 0.0001);
    }
}
