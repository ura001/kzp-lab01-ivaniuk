package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Тести універсального експортера на довільному класі, не пов'язаному з предметною областю магазину.
 */
class CsvExporterTest {

    private enum Status { NEW, DONE }

    /** Базовий клас: успадковане анотоване поле також експортується. */
    private static class Base {
        @CsvColumn("Ідентифікатор")
        private final int id;

        Base(int id) {
            this.id = id;
        }

        int id() {
            return id;
        }
    }

    /** Довільний плоский клас; поля оголошено не в алфавітному порядку. */
    private static final class Ticket extends Base {
        @CsvColumn("Назва")
        private final String title;

        @CsvColumn("Статус")
        private final Status status;

        @CsvColumn("Вартість")
        private final double price;

        private final String hidden = "не експортується";

        Ticket(int id, String title, Status status, double price) {
            super(id);
            this.title = title;
            this.status = status;
            this.price = price;
        }

        String hidden() {
            return hidden + title + status + price;
        }
    }

    /** Клас без анотованих полів. */
    private static final class Plain {
        private final int value = 1;

        int value() {
            return value;
        }
    }

    private static List<String> lines(Path path) throws IOException {
        return Files.readAllLines(path, StandardCharsets.UTF_8);
    }

    @Test
    void headerFollowsSortedJavaFieldNamesAndUsesAnnotationText() throws Exception {
        // Java-імена: id, price, status, title.
        assertEquals(List.of("Ідентифікатор", "Вартість", "Статус", "Назва"), CsvExporter.header(Ticket.class));
    }

    @Test
    void exportsAnyAnnotatedClassWithInheritedFields(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("tickets.csv");
        List<Ticket> tickets = List.of(
                new Ticket(1, "Перший", Status.NEW, 10.5),
                new Ticket(2, "Другий", Status.DONE, 0.0));

        CsvExporter.write(path, Ticket.class, tickets);

        assertEquals(List.of("Ідентифікатор,Вартість,Статус,Назва",
                "1,10.5,NEW,Перший",
                "2,0.0,DONE,Другий"), lines(path));
        // Неанотоване поле hidden в експорт не потрапляє.
        assertTrue(!lines(path).get(0).contains("hidden") && !tickets.get(0).hidden().isEmpty());
    }

    @Test
    void escapesCommaQuoteAndNewline(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("escaped.csv");
        List<Ticket> tickets = List.of(
                new Ticket(1, "З комою, тут", Status.NEW, 1.0),
                new Ticket(2, "Лапки \"так\"", Status.NEW, 1.0),
                new Ticket(3, "Перший\nДругий", Status.NEW, 1.0));

        CsvExporter.write(path, Ticket.class, tickets);
        String csv = Files.readString(path, StandardCharsets.UTF_8);

        assertTrue(csv.contains("\"З комою, тут\""));
        assertTrue(csv.contains("\"Лапки \"\"так\"\"\""));
        assertTrue(csv.contains("\"Перший\nДругий\""));
    }

    @Test
    void writesHeaderOnlyForEmptyList(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("empty.csv");

        CsvExporter.write(path, Ticket.class, List.of());

        assertEquals(List.of("Ідентифікатор,Вартість,Статус,Назва"), lines(path));
    }

    @Test
    void writesUtf8Bytes(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("utf8.csv");

        CsvExporter.write(path, Ticket.class, List.of(new Ticket(1, "Їжак", Status.NEW, 1.0)));
        byte[] bytes = Files.readAllBytes(path);
        byte[] expected = "Ідентифікатор".getBytes(StandardCharsets.UTF_8);

        assertTrue(Arrays.equals(expected, Arrays.copyOf(bytes, expected.length)));
        assertTrue(new String(bytes, StandardCharsets.UTF_8).contains("Їжак"));
    }

    @Test
    void secondExportTruncatesOlderLongerFile(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("again.csv");
        CsvExporter.write(path, Ticket.class, List.of(
                new Ticket(1, "а", Status.NEW, 1.0), new Ticket(2, "б", Status.NEW, 1.0)));

        CsvExporter.write(path, Ticket.class, List.of(new Ticket(3, "в", Status.DONE, 2.0)));

        assertEquals(2, lines(path).size());
    }

    @Test
    void createsMissingParentDirectories(@TempDir Path directory) throws Exception {
        Path path = directory.resolve("a").resolve("b").resolve("nested.csv");

        CsvExporter.write(path, Ticket.class, List.of());

        assertTrue(Files.exists(path));
    }

    @Test
    void classWithoutAnnotatedFieldsIsRejected(@TempDir Path directory) {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(directory.resolve("plain.csv"), Plain.class, List.of(new Plain())));

        assertTrue(exception.getMessage().contains("@CsvColumn"));
    }

    @Test
    void nullRecordInListIsRejected(@TempDir Path directory) {
        List<Ticket> withNull = Arrays.asList(new Ticket(1, "а", Status.NEW, 1.0), null);

        assertThrows(DataStorageException.class,
                () -> CsvExporter.write(directory.resolve("null.csv"), Ticket.class, withNull));
    }

    @Test
    void nullArgumentsAreRejected(@TempDir Path directory) {
        Path path = directory.resolve("x.csv");

        assertThrows(NullPointerException.class, () -> CsvExporter.write(null, Ticket.class, List.of()));
        assertThrows(NullPointerException.class, () -> CsvExporter.write(path, null, List.of()));
        assertThrows(NullPointerException.class, () -> CsvExporter.write(path, Ticket.class, null));
    }

    @Test
    void fileErrorKeepsIoExceptionAsCause(@TempDir Path directory) throws Exception {
        Path folder = directory.resolve("not-a-file");
        Files.createDirectory(folder);

        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(folder, Ticket.class, List.of()));

        assertInstanceOf(IOException.class, exception.getCause());
        assertTrue(exception.getMessage().contains("not-a-file"));
    }

    @Test
    void parentThatIsAFileKeepsIoExceptionAsCause(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("plain-file");
        Files.writeString(file, "x", StandardCharsets.UTF_8);

        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(file.resolve("child.csv"), Ticket.class, List.of()));

        assertInstanceOf(IOException.class, exception.getCause());
    }
}
