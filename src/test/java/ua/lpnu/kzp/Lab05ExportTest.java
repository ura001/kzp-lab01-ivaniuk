package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Тести параметра {@code --export} і інтеграції сховища та CSV-експорту в {@link StoreController}.
 */
class Lab05ExportTest {

    private static final List<String> CONTROL_INPUT = List.of(
            "Ноутбук ASUS;Комп'ютери;35000.50;24;15",
            "Миша бездротова;Периферія;850.00;12;40",
            "Смартфон;Мобільні пристрої;18999.99;12;25",
            "Клавіатура;Периферія;-500.00;12;5",
            "Монітор AOC;Екрани;помилка;36;10");

    private static int run(Path directory, List<String> input, Path export) throws IOException {
        Path inputPath = directory.resolve("input.csv");
        Files.write(inputPath, input, StandardCharsets.UTF_8);
        return new StoreController().run(
                new CliOptions(inputPath, directory.resolve("report.txt"), false, false, export));
    }

    @Test
    void parserReadsExportPath() {
        CliOptions options = new CliParser().parse(new String[] {"--export", "out/products.csv"});

        assertEquals(Path.of("out", "products.csv"), options.exportPath());
    }

    @Test
    void exportIsOffByDefault() {
        assertNull(new CliParser().parse(new String[] {}).exportPath());
        assertNull(new CliOptions(Path.of("a"), Path.of("b"), false, false).exportPath());
    }

    @Test
    void exportWithoutValueIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CliParser().parse(new String[] {"--export"}));
    }

    @Test
    void exportWritesCsvForValidRecordsOnly(@TempDir Path directory) throws Exception {
        Path csv = directory.resolve("products.csv");

        assertEquals(0, run(directory, CONTROL_INPUT, csv));

        assertEquals(List.of("категорія,назва,ціна,залишок,гарантія",
                "COMPUTERS,Ноутбук ASUS,35000.5,15,24",
                "PERIPHERALS,Миша бездротова,850.0,40,12",
                "MOBILE,Смартфон,18999.99,25,12"), Files.readAllLines(csv, StandardCharsets.UTF_8));
    }

    @Test
    void exportedCsvRestoresTheSameRecords(@TempDir Path directory) throws Exception {
        Path csv = directory.resolve("products.csv");
        List<String> input = List.of(
                "Ноутбук ASUS;Комп'ютери;35000.50;24;15",
                "Монітор 27\" Dell;Екрани;7200.00;36;8",
                "Кабель HDMI, 2 м;Периферія;199.90;6;120",
                "Флешка;Аксесуари;250.00;12;60");

        assertEquals(0, run(directory, input, csv));
        List<ProductRecord> restored = ProductRecord.readAll(csv);

        assertEquals(4, restored.size());
        assertEquals(new ProductRecord("Монітор 27\" Dell", ProductCategory.SCREENS, 7200.0, 36, 8), restored.get(1));
        assertEquals(new ProductRecord("Кабель HDMI, 2 м", ProductCategory.PERIPHERALS, 199.9, 6, 120),
                restored.get(2));
        assertEquals(ProductCategory.OTHER, restored.get(3).category());
        assertTrue(Files.readString(csv, StandardCharsets.UTF_8).contains("\"Кабель HDMI, 2 м\""));
    }

    @Test
    void emptyInputExportsHeaderOnly(@TempDir Path directory) throws Exception {
        Path csv = directory.resolve("empty.csv");

        assertEquals(0, run(directory, List.of(), csv));

        assertEquals(List.of("категорія,назва,ціна,залишок,гарантія"),
                Files.readAllLines(csv, StandardCharsets.UTF_8));
    }

    @Test
    void reportDoesNotDependOnExport(@TempDir Path directory) throws Exception {
        Path withoutExport = directory.resolve("a");
        Path withExport = directory.resolve("b");
        Files.createDirectories(withoutExport);
        Files.createDirectories(withExport);

        assertEquals(0, run(withoutExport, CONTROL_INPUT, null));
        assertEquals(0, run(withExport, CONTROL_INPUT, withExport.resolve("products.csv")));

        assertEquals(Files.readString(withoutExport.resolve("report.txt"), StandardCharsets.UTF_8),
                Files.readString(withExport.resolve("report.txt"), StandardCharsets.UTF_8));
    }

    @Test
    void exportFileErrorGivesErrorCode(@TempDir Path directory) throws Exception {
        Path folder = directory.resolve("folder");
        Files.createDirectory(folder);

        assertEquals(1, run(directory, CONTROL_INPUT, folder));
    }

    @Test
    void storeUsesRepositoryForValidProducts(@TempDir Path directory) throws Exception {
        Path csv = directory.resolve("products.csv");

        run(directory, CONTROL_INPUT, csv);
        List<ProductRecord> records = ProductRecord.readAll(csv);
        Repository<ProductRecord> repository = new Repository<>();
        records.forEach(repository::add);

        assertEquals(1, repository.find(record -> record.category() == ProductCategory.MOBILE).size());
        assertEquals(3, repository.all().size());
    }
}
