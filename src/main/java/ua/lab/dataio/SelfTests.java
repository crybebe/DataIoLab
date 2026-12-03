package ua.lab.dataio;

import ua.lab.dataio.io.BinaryCodec;
import ua.lab.dataio.io.CsvCodec;
import ua.lab.dataio.io.ImportResult;
import ua.lab.dataio.io.JsonCodec;
import ua.lab.dataio.model.Product;
import ua.lab.dataio.service.ProductTransformer;
import ua.lab.dataio.validation.ValidationException;

import java.io.PrintStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** Прості автотести без зовнішніх бібліотек (запуск: main). Код завершення 1, якщо є невдалі тести. */
public class SelfTests {

    private static int passed = 0, failed = 0;

    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.out.println("=== SelfTests ===");

        test("CSV: коректний рядок імпортується", () -> {
            ImportResult r = csv("id,name,category,price,quantity,addedDate\n1,A,Дім,10.5,2,2025-01-01\n");
            check(r.products().size() == 1 && r.errors().isEmpty());
            check(r.products().get(0).price() == 10.5);
        });
        test("CSV: кома та лапки в полі", () -> {
            ImportResult r = csv("id,name,category,price,quantity,addedDate\n1,\"A, \"\"B\"\"\",Дім,1,1,2025-01-01\n");
            check(r.products().get(0).name().equals("A, \"B\""));
        });
        test("CSV: від'ємна ціна -> помилка рядка, імпорт триває", () -> {
            ImportResult r = csv("id,name,category,price,quantity,addedDate\n1,A,Дім,-1,1,2025-01-01\n2,B,Дім,5,1,2025-01-01\n");
            check(r.products().size() == 1 && r.errors().size() == 1);
        });
        test("CSV: дублікат id відхиляється", () -> {
            ImportResult r = csv("id,name,category,price,quantity,addedDate\n1,A,Дім,1,1,2025-01-01\n1,B,Дім,1,1,2025-01-01\n");
            check(r.products().size() == 1 && r.errors().get(0).contains("дублікат"));
        });
        test("CSV: порожній файл -> ValidationException", () -> {
            try { csv(""); check(false); } catch (ValidationException expected) { /* ok */ }
        });
        test("CSV: немає потрібної колонки -> ValidationException", () -> {
            try { csv("id,name\n1,A\n"); check(false); } catch (ValidationException expected) { /* ok */ }
        });
        test("JSON: коректний масив", () -> {
            ImportResult r = JsonCodec.readString("[{\"id\":1,\"name\":\"A\",\"category\":\"Дім\",\"price\":2,\"quantity\":3,\"addedDate\":\"2025-01-01\"}]");
            check(r.products().size() == 1 && r.errors().isEmpty());
        });
        test("JSON: синтаксична помилка -> ValidationException", () -> {
            try { JsonCodec.readString("[{\"id\":1,}]"); check(false); } catch (ValidationException expected) { /* ok */ }
        });
        test("JSON: корінь не масив -> ValidationException", () -> {
            try { JsonCodec.readString("{\"a\":1}"); check(false); } catch (ValidationException expected) { /* ok */ }
        });
        test("JSON: null у полі = відсутнє поле", () -> {
            ImportResult r = JsonCodec.readString("[{\"id\":1,\"name\":\"A\",\"category\":\"Дім\",\"price\":null,\"quantity\":3,\"addedDate\":\"2025-01-01\"}]");
            check(r.products().isEmpty() && r.errors().size() == 1);
        });
        test("Round-trip CSV та JSON зберігає дані (спецсимволи)", () -> {
            List<Product> src = List.of(
                    new Product(1, "Назва, з комою \"і лапками\"", "Дім", 99.99, 3, LocalDate.of(2025, 2, 3)),
                    new Product(2, "Простий", "Книги", 0, 0, LocalDate.of(2024, 12, 31)));
            StringWriter c = new StringWriter(); CsvCodec.write(src, c);
            check(CsvCodec.read(new StringReader(c.toString())).products().equals(src));
            StringWriter j = new StringWriter(); JsonCodec.write(src, j);
            check(JsonCodec.readString(j.toString()).products().equals(src));
        });
        test("Java-серіалізація та власний binary: round-trip", () -> {
            List<Product> src = List.of(new Product(1, "Ж", "К", 1.5, 2, LocalDate.of(2025, 1, 1)));
            check(BinaryCodec.<java.util.ArrayList<Product>>javaDeserialize(BinaryCodec.javaSerialize(new java.util.ArrayList<>(src))).equals(src));
            check(BinaryCodec.customDeserialize(BinaryCodec.customSerialize(src)).equals(src));
        });
        test("Знижка: ціна округлюється до копійок, інші категорії не змінюються", () -> {
            List<Product> src = List.of(
                    new Product(1, "A", "Дім", 100.0, 1, LocalDate.of(2025, 1, 1)),
                    new Product(2, "B", "Книги", 100.0, 1, LocalDate.of(2025, 1, 1)));
            List<Product> r = ProductTransformer.applyDiscount(src, "дім", 15);
            check(r.get(0).price() == 85.0 && r.get(1).price() == 100.0);
        });
        test("Знижка поза 0..100 -> IllegalArgumentException", () -> {
            try { ProductTransformer.applyDiscount(List.of(), "Дім", 101); check(false); }
            catch (IllegalArgumentException expected) { /* ok */ }
        });

        System.out.printf("%nПройдено: %d, провалено: %d%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    private static ImportResult csv(String text) throws Exception {
        return CsvCodec.read(new StringReader(text));
    }

    private interface Body { void run() throws Exception; }

    private static void test(String name, Body b) {
        try {
            b.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("  [FAIL] " + name + " -> " + t);
        }
    }

    private static void check(boolean cond) {
        if (!cond) throw new AssertionError("перевірка не виконалась");
    }
}
