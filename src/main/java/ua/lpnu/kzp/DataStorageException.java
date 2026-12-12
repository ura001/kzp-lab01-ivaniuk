package ua.lpnu.kzp;

/**
 * Повідомляє про помилку зберігання даних, формату CSV або рефлексії.
 * Першопричина (наприклад, {@link java.io.IOException} чи {@link NumberFormatException})
 * зберігається як {@link #getCause()}.
 */
public class DataStorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Створює виняток із повідомленням.
     *
     * @param message пояснення помилки
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * Створює виняток із повідомленням і першопричиною.
     *
     * @param message пояснення помилки
     * @param cause першопричина
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
