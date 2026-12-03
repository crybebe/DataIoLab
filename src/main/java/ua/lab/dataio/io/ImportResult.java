package ua.lab.dataio.io;

import ua.lab.dataio.model.Product;

import java.util.ArrayList;
import java.util.List;

/** Результат імпорту: коректні об'єкти + список помилок із номерами записів. */
public final class ImportResult {
    private final List<Product> products = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    public List<Product> products() { return products; }
    public List<String> errors() { return errors; }

    public void addError(String location, String message) {
        errors.add(location + ": " + message);
    }

    @Override
    public String toString() {
        return "Імпортовано: " + products.size() + ", помилок: " + errors.size();
    }
}
