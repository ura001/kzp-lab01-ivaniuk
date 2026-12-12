package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Тести плоского запису {@link ProductRecord}: валідація, розбір CSV, помилки з причиною та round-trip.
 */
class ProductRecordTest {

    private static final double DELTA = 0.0001;

    private static List<ProductRecord> sample() {
        return List.of(
                new ProductRecord("Ноутбук ASUS", ProductCategory.COMPUTERS, 35000.50, 24, 15),
                new ProductRecord("Смартфон", ProductCategory.MOBILE, 18999.99, 12, 25),
                new ProductRecord("Миша бездротова", ProductCategory.PERIPHERALS, 850.0, 12, 40),
                new ProductRecord("Кабель HDMI, 2 м", ProductCategory.PERIPHERALS, 199.9, 6, 120),
                new ProductRecord("Монітор 27\" Dell", ProductCategory.SCREENS, 7200.0, 36, 8),
                new ProductRecord("Опис\nу два рядки", ProductCategory.OTHER, 99.5, 0, 0));
    }

    @Test
    void storesFieldsAndKey() {
        ProductRecord record = new ProductRecord("Смартфон", ProductCategory.MOBILE, 18999.99, 12, 25);

        assertEquals("Смартфон", record.name());
        assertSame(ProductCategory.MOBILE, record.category());
        assertEquals(18999.99, record.price(), DELTA);
        assertEquals(12, record.warrantyMonths());
        assertEquals(25, record.stock());
        assertEquals("Смартфон / MOBILE", record.key());
    }

    @Test
    void modelRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new ProductRecord(null, ProductCategory.OTHER, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ProductRecord("  ", ProductCategory.OTHER, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ProductRecord("Товар", null, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ProductRecord("Товар", ProductCategory.OTHER, -1, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new ProductRecord("Товар", ProductCategory.OTHER, Double.NaN, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ProductRecord("Товар", ProductCategory.OTHER, 1, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new ProductRecord("Товар", ProductCategory.OTHER, 1, 1, -1));
    }

    @Test
    void acceptsZeroBoundaries() {
        ProductRecord record = new ProductRecord("Товар", ProductCategory.OTHER, 0.0, 0, 0);

        assertEquals(0.0, record.price(), DELTA);
    }

    @Test
    void headerFollowsSortedJavaNamesWithAnnotationText() throws Exception {
        // Java-імена: category, name, price, stock, warrantyMonths.
        assertEquals(List.of("категорія", "назва", "ціна", "залишок", "гарантія"),
                CsvExporter.header(ProductRecord.class));
    }

    @Test
    void parsesCsvLineInExportOrder() throws Exception {
        ProductRecord record = ProductRecord.fromCsv("SCREENS,\"Монітор 27\"\" Dell\",7200.0,8,36");

        assertEquals(new ProductRecord("Монітор 27\" Dell", ProductCategory.SCREENS, 7200.0, 36, 8), record);
    }

    @Test
    void wrongFieldCountIsFormatError() {
        DataStorageException exception =
                assertThrows(DataStorageException.class, () -> ProductRecord.fromCsv("COMPUTERS,Ноутбук,1000.0"));

        assertTrue(exception.getMessage().contains("5"));
    }

    @Test
    void badNumberKeepsNumberFormatExceptionAsCause() {
        DataStorageException price = assertThrows(DataStorageException.class,
                () -> ProductRecord.fromCsv("COMPUTERS,Ноутбук,дорого,3,24"));
        DataStorageException stock = assertThrows(DataStorageException.class,
                () -> ProductRecord.fromCsv("COMPUTERS,Ноутбук,1000.0,багато,24"));

        assertInstanceOf(NumberFormatException.class, price.getCause());
        assertInstanceOf(NumberFormatException.class, stock.getCause());
        assertTrue(price.getMessage().contains("ціна"));
        assertTrue(stock.getMessage().contains("залишок"));
    }

    @Test
    void unknownEnumKeepsIllegalArgumentExceptionAsCause() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> ProductRecord.fromCsv("PHONES,Телефон,1000.0,3,24"));

        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertTrue(exception.getMessage().contains("PHONES"));
    }

    @Test
    void invalidModelValueKeepsCauseFromConstructor() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> ProductRecord.fromCsv("COMPUTERS,Ноутбук,-5.0,3,24"));

        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    @Test
    void equalsAndHashCodeUseAllFields() {
        ProductRecord first = new ProductRecord("Миша", ProductCategory.PERIPHERALS, 850.0, 12, 40);
        ProductRecord same = new ProductRecord("Миша", ProductCategory.PERIPHERALS, 850.0, 12, 40);
        ProductRecord otherStock = new ProductRecord("Миша", ProductCategory.PERIPHERALS, 850.0, 12, 41);
        Set<ProductRecord> set = new HashSet<>(List.of(first, same, otherStock));

        assertEquals(first, same);
        assertEquals(first.hashCode(), same.hashCode());
        assertNotEquals(first, otherStock);
        assertEquals(2, set.size());
        assertFalse(first.equals(null));
    }

    @Test
    void convertsToAndFromPolymorphicProduct() {
        Product product = new Laptop("Смартфон", "Мобільні пристрої", 18999.99, 12, 25);

        ProductRecord record = ProductRecord.from(product);
        Product restored = record.toProduct();

        assertSame(ProductCategory.MOBILE, record.category());
        assertEquals(Laptop.class, restored.getClass());
        assertEquals(product.getName(), restored.getName());
        assertEquals(product.warrantyCost(), restored.warrantyCost(), DELTA);
    }

    @Test
    void roundTripRestoresEqualRecordsInSameOrder(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("products.csv");
        List<ProductRecord> original = sample();

        CsvExporter.write(path, ProductRecord.class, original);
        List<ProductRecord> restored = ProductRecord.readAll(path);

        assertEquals(original, restored);
    }

    @Test
    void multilineFieldTakesMoreThanOnePhysicalLine(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("multiline.csv");
        List<ProductRecord> original = sample();

        CsvExporter.write(path, ProductRecord.class, original);
        List<String> physicalLines = Files.readAllLines(path, StandardCharsets.UTF_8);

        // Заголовок + 6 записів + 1 додатковий фізичний рядок через перенесення в назві.
        assertEquals(1 + original.size() + 1, physicalLines.size());
        assertEquals(original.size(), ProductRecord.readAll(path).size());
    }

    @Test
    void headerOnlyFileGivesEmptyList(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("empty.csv");
        CsvExporter.write(path, ProductRecord.class, List.of());

        assertEquals(List.of("категорія,назва,ціна,залишок,гарантія"),
                Files.readAllLines(path, StandardCharsets.UTF_8));
        assertTrue(ProductRecord.readAll(path).isEmpty());
    }

    @Test
    void completelyEmptyFileIsAnError(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("zero.csv");
        Files.writeString(path, "", StandardCharsets.UTF_8);

        assertThrows(DataStorageException.class, () -> ProductRecord.readAll(path));
    }

    @Test
    void wrongHeaderIsAnError(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("wrong.csv");
        Files.writeString(path, "a,b,c,d,e\nCOMPUTERS,Ноутбук,1.0,1,1\n", StandardCharsets.UTF_8);

        DataStorageException exception = assertThrows(DataStorageException.class, () -> ProductRecord.readAll(path));

        assertTrue(exception.getMessage().contains("Заголовок"));
    }

    @Test
    void invalidRecordMessageNamesRecordNumberAndKeepsCause(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("broken.csv");
        Files.writeString(path, "категорія,назва,ціна,залишок,гарантія\n"
                + "COMPUTERS,Ноутбук,1000.0,3,24\n"
                + "COMPUTERS,Зламаний,дорого,3,24\n", StandardCharsets.UTF_8);

        DataStorageException exception = assertThrows(DataStorageException.class, () -> ProductRecord.readAll(path));

        assertTrue(exception.getMessage().contains("CSV-запис 2"));
        assertInstanceOf(DataStorageException.class, exception.getCause());
        assertInstanceOf(NumberFormatException.class, exception.getCause().getCause());
    }

    @Test
    void missingFileKeepsIoExceptionAsCause(@TempDir Path directory) {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> ProductRecord.readAll(directory.resolve("absent.csv")));

        assertInstanceOf(IOException.class, exception.getCause());
    }

    @Test
    void invalidUtf8KeepsCharacterCodingExceptionAsCause(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("latin1.csv");
        Files.write(path, new byte[] {(byte) 0xC0, (byte) 0xAF, (byte) 0xFF});

        DataStorageException exception = assertThrows(DataStorageException.class, () -> ProductRecord.readAll(path));

        assertInstanceOf(IOException.class, exception.getCause());
    }

    @Test
    void keyDistinguishesSameNameInDifferentCategories() {
        ProductRecord laptop = new ProductRecord("Pro", ProductCategory.COMPUTERS, 1, 1, 1);
        ProductRecord screen = new ProductRecord("Pro", ProductCategory.SCREENS, 1, 1, 1);

        assertNotEquals(laptop.key(), screen.key());
    }
}
