package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Тести документного CSV-парсера: лапки, коми та перенесення рядків.
 */
class CsvParserTest {

    @Test
    void parsesSimpleRecordsWithBothLineSeparators() throws Exception {
        assertEquals(List.of(List.of("a", "b"), List.of("c", "d")), CsvParser.parseDocument("a,b\nc,d\n"));
        assertEquals(List.of(List.of("a", "b"), List.of("c", "d")), CsvParser.parseDocument("a,b\r\nc,d\r\n"));
        assertEquals(List.of(List.of("a", "b"), List.of("c", "d")), CsvParser.parseDocument("a,b\nc,d"));
    }

    @Test
    void keepsCommaInsideQuotes() throws Exception {
        assertEquals(List.of("A-03", "ART", "Карти, що говорять", "1988"),
                CsvParser.parse("A-03,ART,\"Карти, що говорять\",1988"));
    }

    @Test
    void doubledQuoteBecomesOneQuote() throws Exception {
        assertEquals(List.of("Монітор 27\" Dell", "x"), CsvParser.parse("\"Монітор 27\"\" Dell\",x"));
    }

    @Test
    void newlineInsideQuotesDoesNotEndRecord() throws Exception {
        List<List<String>> rows = CsvParser.parseDocument("h1,h2\n\"перший\nдругий\",x\n");

        assertEquals(2, rows.size());
        assertEquals("перший\nдругий", rows.get(1).get(0));
    }

    @Test
    void emptyFieldsAreKept() throws Exception {
        assertEquals(List.of("", "b", ""), CsvParser.parse(",b,"));
    }

    @Test
    void emptyDocumentHasNoRecords() throws Exception {
        assertTrue(CsvParser.parseDocument("").isEmpty());
    }

    @Test
    void parseRequiresExactlyOneRecord() {
        assertThrows(DataStorageException.class, () -> CsvParser.parse("a,b\nc,d"));
        assertThrows(DataStorageException.class, () -> CsvParser.parse(""));
    }

    @Test
    void rejectsUnclosedQuote() {
        DataStorageException exception =
                assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("a,\"незакрите"));

        assertEquals("Незакриті CSV-лапки", exception.getMessage());
    }

    @Test
    void rejectsSymbolAfterClosingQuote() {
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("\"a\"b,c"));
    }

    @Test
    void rejectsNullDocument() {
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument(null));
    }

    @Test
    void plainSplitWouldBreakQuotedComma() throws Exception {
        String line = "\"Кабель HDMI, 2 м\",120";

        assertEquals(3, line.split(",").length);
        assertEquals(2, CsvParser.parse(line).size());
    }
}
