package ua.lab.dataio.io;

import ua.lab.dataio.model.Product;
import ua.lab.dataio.validation.ProductValidator;
import ua.lab.dataio.validation.ValidationException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Власна реалізація CSV (RFC 4180 у спрощеному вигляді): роздільник кома,
 * поля в лапках, подвоєні лапки як екранування. Багаторядкові поля не підтримуються.
 */
public final class CsvCodec {

    private CsvCodec() { }

    // ---------- читання ----------

    public static ImportResult read(Reader reader) throws IOException, ValidationException {
        ImportResult result = new ImportResult();
        BufferedReader br = reader instanceof BufferedReader b ? b : new BufferedReader(reader);

        String headerLine = br.readLine();
        if (headerLine == null) {
            throw new ValidationException("CSV-файл порожній (немає заголовка)");
        }
        if (headerLine.startsWith("\uFEFF")) headerLine = headerLine.substring(1); // BOM
        List<String> header = splitLine(headerLine);
        for (String f : ProductValidator.FIELDS) {
            if (!header.contains(f)) {
                throw new ValidationException("У заголовку CSV відсутня колонка '" + f + "'. Отримано: " + header);
            }
        }

        Set<Integer> seenIds = new HashSet<>();
        int lineNo = 1;
        String line;
        while ((line = br.readLine()) != null) {
            lineNo++;
            if (line.isBlank()) continue;
            String where = "рядок " + lineNo;
            try {
                List<String> cells = splitLine(line);
                if (cells.size() != header.size()) {
                    throw new ValidationException("очікувалось " + header.size() + " колонок, отримано " + cells.size());
                }
                Map<String, String> raw = new LinkedHashMap<>();
                for (int i = 0; i < header.size(); i++) raw.put(header.get(i), cells.get(i));
                Product p = ProductValidator.parseAndValidate(raw);
                if (!seenIds.add(p.id())) {
                    throw new ValidationException("дублікат id=" + p.id());
                }
                result.products().add(p);
            } catch (ValidationException e) {
                result.addError(where, e.getMessage());
            }
        }
        return result;
    }

    static List<String> splitLine(String line) throws ValidationException {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else inQuotes = false;
                } else cur.append(c);
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                out.add(cur.toString());
                cur.setLength(0);
            } else cur.append(c);
        }
        if (inQuotes) throw new ValidationException("незакриті лапки");
        out.add(cur.toString());
        return out;
    }

    // ---------- запис ----------

    public static void write(List<Product> products, Writer w) throws IOException {
        w.write(String.join(",", ProductValidator.FIELDS));
        w.write('\n');
        for (Product p : products) {
            w.write(Integer.toString(p.id())); w.write(',');
            w.write(escape(p.name())); w.write(',');
            w.write(escape(p.category())); w.write(',');
            w.write(String.format(Locale.ROOT, "%s", p.price())); w.write(',');
            w.write(Integer.toString(p.quantity())); w.write(',');
            w.write(p.addedDate().toString());
            w.write('\n');
        }
        w.flush();
    }

    static String escape(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
