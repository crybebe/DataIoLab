package ua.lab.dataio.bench;

import ua.lab.dataio.io.BinaryCodec;
import ua.lab.dataio.io.CsvCodec;
import ua.lab.dataio.io.JsonCodec;
import ua.lab.dataio.model.Product;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Коротке вимірювання: розмір і швидкодія для 4 форматів.
 * Методика: 3 прогрівальних прогони, далі 7 вимірювальних; береться медіана (мс).
 * Увага: текстові формати включають валідацію під час читання (як у реальному імпорті).
 */
public final class Benchmark {

    private static final int WARMUP = 3;
    private static final int RUNS = 7;

    @FunctionalInterface
    private interface IoAction<T> { T run() throws Exception; }

    public record Row(String format, long bytes, double serializeMs, double deserializeMs) { }

    public static List<Product> generate(int n, long seed) {
        Random rnd = new Random(seed);
        String[] cats = {"Електроніка", "Книги", "Одяг", "Дім", "Спорт", "Іграшки"};
        List<Product> list = new ArrayList<>(n);
        LocalDate base = LocalDate.of(2024, 1, 1);
        for (int i = 1; i <= n; i++) {
            list.add(new Product(i, "Товар №" + i, cats[rnd.nextInt(cats.length)],
                    Math.round(rnd.nextDouble() * 100000) / 100.0, rnd.nextInt(500),
                    base.plusDays(rnd.nextInt(600))));
        }
        return list;
    }

    public static List<Row> run(List<Product> data) throws Exception {
        List<Row> rows = new ArrayList<>();

        rows.add(measure("Java Serializable", data,
                () -> BinaryCodec.javaSerialize(new ArrayList<>(data)),
                bytes -> BinaryCodec.<List<Product>>javaDeserialize((byte[]) bytes), true));

        rows.add(measure("Власний binary", data,
                () -> BinaryCodec.customSerialize(data),
                bytes -> BinaryCodec.customDeserialize((byte[]) bytes), true));

        rows.add(measure("JSON (текст)", data,
                () -> { StringWriter sw = new StringWriter(); JsonCodec.write(data, sw); return sw.toString(); },
                text -> JsonCodec.read(new StringReader((String) text)).products(), false));

        rows.add(measure("CSV (текст)", data,
                () -> { StringWriter sw = new StringWriter(); CsvCodec.write(data, sw); return sw.toString(); },
                text -> CsvCodec.read(new StringReader((String) text)).products(), false));

        return rows;
    }

    private interface Decoder { List<Product> decode(Object encoded) throws Exception; }

    private static Row measure(String name, List<Product> data, IoAction<Object> enc, Decoder dec,
                               boolean binary) throws Exception {
        Object encoded = null;
        for (int i = 0; i < WARMUP; i++) { encoded = enc.run(); dec.decode(encoded); }

        double[] se = new double[RUNS];
        double[] de = new double[RUNS];
        for (int i = 0; i < RUNS; i++) {
            long t0 = System.nanoTime();
            encoded = enc.run();
            long t1 = System.nanoTime();
            List<Product> back = dec.decode(encoded);
            long t2 = System.nanoTime();
            se[i] = (t1 - t0) / 1e6;
            de[i] = (t2 - t1) / 1e6;
            if (!back.equals(data)) {
                throw new IllegalStateException("Формат '" + name + "': дані після round-trip відрізняються!");
            }
        }
        long size = binary ? ((byte[]) encoded).length
                           : ((String) encoded).getBytes(StandardCharsets.UTF_8).length;
        return new Row(name, size, median(se), median(de));
    }

    private static double median(double[] a) {
        double[] c = a.clone();
        Arrays.sort(c);
        return c[c.length / 2];
    }

    public static void print(int n, List<Row> rows) {
        System.out.printf("%n=== N = %,d об'єктів ===%n", n);
        System.out.printf("%-20s %12s %14s %16s %10s%n", "Формат", "Розмір, байт", "Serialize, мс", "Deserialize, мс", "Байт/об'єкт");
        System.out.println("-".repeat(78));
        for (Row r : rows) {
            System.out.printf("%-20s %,12d %14.2f %16.2f %10.1f%n",
                    r.format(), r.bytes(), r.serializeMs(), r.deserializeMs(), (double) r.bytes() / n);
        }
        long base = rows.get(2).bytes(); // JSON як текстовий еталон
        System.out.println("Розмір відносно JSON:");
        for (Row r : rows) {
            System.out.printf("  %-20s %6.1f%%%n", r.format(), 100.0 * r.bytes() / base);
        }
    }
}
