package ua.lab.dataio.validation;

/** Помилка вхідних даних (формат файлу, некоректне значення поля тощо). */
public class ValidationException extends Exception {
    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
