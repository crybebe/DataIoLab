package ua.lab.dataio.validation;

import ua.lab.dataio.model.Product;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Перетворює «сирий» рядок (назва поля -> текст) у Product та перевіряє бізнес-правила.
 * Усі знайдені помилки збираються разом, а не лише перша.
 */
public final class ProductValidator {

    public static final List<String> FIELDS =
            List.of("id", "name", "category", "price", "quantity", "addedDate");

    private ProductValidator() { }

    /** Повертає Product або кидає ValidationException з усіма проблемами рядка. */
    public static Product parseAndValidate(Map<String, String> raw) throws ValidationException {
        List<String> errors = new ArrayList<>();

        for (String f : FIELDS) {
            if (raw.get(f) == null) {
                errors.add("відсутнє поле '" + f + "'");
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(String.join("; ", errors));
        }

        int id = 0;
        int quantity = 0;
        double price = 0;
        LocalDate date = null;

        try {
            id = Integer.parseInt(raw.get("id").trim());
            if (id <= 0) errors.add("id має бути > 0 (отримано " + id + ")");
        } catch (NumberFormatException e) {
            errors.add("id не є цілим числом: '" + raw.get("id") + "'");
        }

        String name = raw.get("name").trim();
        if (name.isEmpty()) errors.add("name не може бути порожнім");
        else if (name.length() > 100) errors.add("name довший за 100 символів");
        else if (name.indexOf('\n') >= 0 || name.indexOf('\r') >= 0) errors.add("name містить перенесення рядка");

        String category = raw.get("category").trim();
        if (category.isEmpty()) errors.add("category не може бути порожньою");

        try {
            price = Double.parseDouble(raw.get("price").trim());
            if (Double.isNaN(price) || Double.isInfinite(price)) errors.add("price не є скінченним числом");
            else if (price < 0) errors.add("price не може бути від'ємною (" + price + ")");
        } catch (NumberFormatException e) {
            errors.add("price не є числом: '" + raw.get("price") + "'");
        }

        try {
            quantity = Integer.parseInt(raw.get("quantity").trim());
            if (quantity < 0) errors.add("quantity не може бути від'ємною (" + quantity + ")");
        } catch (NumberFormatException e) {
            errors.add("quantity не є цілим числом: '" + raw.get("quantity") + "'");
        }

        try {
            date = LocalDate.parse(raw.get("addedDate").trim());
            if (date.isAfter(LocalDate.now())) errors.add("addedDate у майбутньому: " + date);
        } catch (DateTimeParseException e) {
            errors.add("addedDate має формат yyyy-MM-dd: '" + raw.get("addedDate") + "'");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(String.join("; ", errors));
        }
        return new Product(id, name, category, price, quantity, date);
    }
}
