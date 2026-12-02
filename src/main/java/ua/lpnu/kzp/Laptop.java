package ua.lpnu.kzp;

/**
 * Портативна техніка з акумулятором (ноутбуки, мобільні пристрої).
 * Гарантійна вартість складається з відсотка від ціни за кожен рік гарантії
 * та фіксованого резерву на заміну акумулятора за кожен повний рік.
 */
public final class Laptop extends Product {

    private static final double YEARLY_RATE = 0.03;
    private static final double BATTERY_RESERVE_PER_YEAR = 250.0;
    private static final double MONTHS_IN_YEAR = 12.0;

    /**
     * Створює портативний товар.
     *
     * @param name назва товару
     * @param category категорія товару, що відповідає {@link ProductKind#LAPTOP}
     * @param price ціна в гривнях
     * @param warrantyMonths гарантія в місяцях
     * @param stock залишок на складі
     */
    public Laptop(String name, String category, double price, int warrantyMonths, int stock) {
        super(name, category, price, warrantyMonths, stock, ProductKind.LAPTOP);
    }

    /**
     * Обчислює гарантійну вартість: 3 % ціни за рік плюс 250 грн резерву акумулятора за кожен повний рік.
     *
     * @return гарантійна вартість у гривнях
     */
    @Override
    public double warrantyCost() {
        int months = getWarrantyMonths();
        int fullYears = (int) (months / MONTHS_IN_YEAR);
        return getPrice() * YEARLY_RATE * (months / MONTHS_IN_YEAR)
                + BATTERY_RESERVE_PER_YEAR * fullYears;
    }
}
