package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/**
 * Тести типобезпечного сховища {@link Repository}.
 */
class RepositoryTest {

    @Test
    void storesRecordsInInsertionOrder() {
        Repository<String> repository = new Repository<>();
        repository.add("перший");
        repository.add("другий");

        assertEquals(List.of("перший", "другий"), repository.all());
    }

    @Test
    void snapshotIsImmutable() {
        Repository<String> repository = new Repository<>();
        repository.add("запис");
        List<String> snapshot = repository.all();

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("зовні"));
        assertEquals(1, repository.all().size());
    }

    @Test
    void laterAdditionsDoNotChangeEarlierSnapshot() {
        Repository<Integer> repository = new Repository<>();
        repository.add(1);
        List<Integer> before = repository.all();
        repository.add(2);

        assertEquals(List.of(1), before);
        assertEquals(List.of(1, 2), repository.all());
    }

    @Test
    void findsRecordsByPredicate() {
        Repository<Product> repository = new Repository<>();
        repository.add(new Laptop("Ноутбук", "Комп'ютери", 30000.0, 24, 3));
        repository.add(new Peripheral("Миша", "Периферія", 800.0, 12, 0));

        List<Product> inStock = repository.find(product -> product.getStock() > 0);

        assertEquals(1, inStock.size());
        assertEquals("Ноутбук", inStock.get(0).getName());
    }

    @Test
    void findAcceptsPredicateOfSupertype() {
        Repository<String> repository = new Repository<>();
        repository.add("alpha");
        repository.add("beta");
        Predicate<Object> startsWithA = value -> value.toString().startsWith("a");

        assertEquals(List.of("alpha"), repository.find(startsWithA));
    }

    @Test
    void emptyRepositoryGivesEmptyResults() {
        Repository<String> repository = new Repository<>();

        assertTrue(repository.all().isEmpty());
        assertTrue(repository.find(value -> true).isEmpty());
    }

    @Test
    void rejectsNullRecordAndNullCondition() {
        Repository<String> repository = new Repository<>();

        assertThrows(NullPointerException.class, () -> repository.add(null));
        assertThrows(NullPointerException.class, () -> repository.find(null));
    }
}
