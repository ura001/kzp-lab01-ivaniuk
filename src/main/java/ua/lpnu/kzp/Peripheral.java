package ua.lpnu.kzp;

/**
 * Периферія й аксесуари (миші, клавіатури, монітори).
 * Гарантійна вартість — відсоток від ціни за кожен рік гарантії,
 * але не більше фіксованої частки ціни товару.
 */
public final class Peripheral extends Product {

    private static final double YEARLY_RATE = 0.015;
    private static final double MAX_SHARE_OF_PRICE = 0.10;
    private static final double MONTHS_IN_YEAR = 12.0;

    /**
     * Створює периферійний товар.
     *
     * @param name назва товару
     * @param category категорія товару, що відповідає {@link ProductKind#PERIPHERAL}
     * @param price ціна в гривнях
     * @param warrantyMonths гарантія в місяцях
     * @param stock залишок на складі
     */
    public Peripheral(String name, String category, double price, int warrantyMonths, int stock) {
        super(name, category, price, warrantyMonths, stock, ProductKind.PERIPHERAL);
    }

    /**
     * Обчислює гарантійну вартість: 1,5 % ціни за рік, але не більше 10 % ціни.
     *
     * @return гарантійна вартість у гривнях
     */
    @Override
    public double warrantyCost() {
        double yearly = getPrice() * YEARLY_RATE * (getWarrantyMonths() / MONTHS_IN_YEAR);
        return Math.min(yearly, getPrice() * MAX_SHARE_OF_PRICE);
    }
}
