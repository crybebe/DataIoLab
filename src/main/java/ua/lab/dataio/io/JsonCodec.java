package ua.lab.dataio.io;

import ua.lab.dataio.model.Product;
import ua.lab.dataio.validation.ProductValidator;
import ua.lab.dataio.validation.ValidationException;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Імпорт/експорт колекції Product у форматі JSON (масив об'єктів). */
public final class JsonCodec {

    private JsonCodec() { }

    public static ImportResult read(Reader reader) throws IOException, ValidationException {
        StringWriter sw = new StringWriter();
        reader.transferTo(sw);
        return readString(sw.toString());
    }

    public static ImportResult readString(String text) throws ValidationException {
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        if (text.isBlank()) throw new ValidationException("JSON-файл порожній");

        Object root = MiniJson.parse(text);
        if (!(root instanceof List<?> items)) {
            throw new ValidationException("Корінь JSON має бути масивом об'єктів");
        }

        ImportResult result = new ImportResult();
        Set<Integer> seenIds = new HashSet<>();
        int index = 0;
        for (Object item : items) {
            index++;
            String where = "елемент #" + index;
            try {
                if (!(item instanceof Map<?, ?> obj)) {
                    throw new ValidationException("очікувався об'єкт, отримано " + describe(item));
                }
                Map<String, String> raw = new LinkedHashMap<>();
                for (Map.Entry<?, ?> e : obj.entrySet()) {
                    Object v = e.getValue();
                    if (v instanceof BigDecimal bd) raw.put((String) e.getKey(), bd.toPlainString());
                    else if (v instanceof String str) raw.put((String) e.getKey(), str);
                    else if (v != null) raw.put((String) e.getKey(), String.valueOf(v));
                    // null -> поле вважається відсутнім
                }
                Product p = ProductValidator.parseAndValidate(raw);
                if (!seenIds.add(p.id())) throw new ValidationException("дублікат id=" + p.id());
                result.products().add(p);
            } catch (ValidationException e) {
                result.addError(where, e.getMessage());
            }
        }
        return result;
    }

    private static String describe(Object o) {
        if (o == null) return "null";
        if (o instanceof List) return "масив";
        if (o instanceof String) return "рядок";
        return o.getClass().getSimpleName();
    }

    public static void write(List<Product> products, Writer w) throws IOException {
        w.write("[\n");
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            w.write("  {\"id\": " + p.id()
                    + ", \"name\": " + MiniJson.quote(p.name())
                    + ", \"category\": " + MiniJson.quote(p.category())
                    + ", \"price\": " + String.format(Locale.ROOT, "%s", p.price())
                    + ", \"quantity\": " + p.quantity()
                    + ", \"addedDate\": \"" + p.addedDate() + "\"}");
            w.write(i + 1 < products.size() ? ",\n" : "\n");
        }
        w.write("]\n");
        w.flush();
    }
}
