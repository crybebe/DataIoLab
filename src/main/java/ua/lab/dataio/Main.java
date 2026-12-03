package ua.lab.dataio;

import ua.lab.dataio.bench.Benchmark;
import ua.lab.dataio.io.BinaryCodec;
import ua.lab.dataio.io.FileService;
import ua.lab.dataio.io.ImportResult;
import ua.lab.dataio.model.Product;
import ua.lab.dataio.service.ProductTransformer;
import ua.lab.dataio.service.ProductTransformer.CategorySummary;
import ua.lab.dataio.validation.ValidationException;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Лабораторна: імпорт/експорт (CSV, JSON), перетворення, серіалізація, валідація.
 * Запуск без аргументів виконує всі частини; аргументи 1, 2, 3 — окремі частини.
 */
public class Main {

    private static final Path DATA = Path.of("data");
    private static final Path OUT = Path.of("out");

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));

        List<String> parts = args.length == 0 ? List.of("1", "2", "3") : List.of(args);
        if (parts.contains("1")) task1ImportTransformExport();
        if (parts.contains("2")) task2SerializationAndBenchmark();
        if (parts.contains("3")) task3ValidationAndErrors();
    }

    // ===================== ЗАВДАННЯ 1 =====================

    static void task1ImportTransformExport() throws Exception {
        header("ЗАВДАННЯ 1. Імпорт -> перетворення -> експорт");

        System.out.println("\n[1.1] Імпорт CSV: data/products.csv");
        ImportResult csv = FileService.importFile(DATA.resolve("products.csv"));
        System.out.println(csv);
        printProducts(csv.products());

        System.out.println("\n[1.2] Імпорт JSON: data/products.json");
        ImportResult json = FileService.importFile(DATA.resolve("products.json"));
        System.out.println(json);
        printProducts(json.products());

        List<Product> all = new ArrayList<>(csv.products());
        all.addAll(json.products());
        System.out.println("\nРазом об'єднано: " + all.size() + " товарів");

        System.out.println("\n[1.3] Перетворення");
        List<Product> step1 = ProductTransformer.applyDiscount(all, "Електроніка", 15);
        System.out.println(" - знижка 15% на категорію «Електроніка» застосована");
        List<Product> step2 = ProductTransformer.onlyInStock(step1);
        System.out.println(" - залишено лише товари в наявності: " + step1.size() + " -> " + step2.size());
        List<Product> result = ProductTransformer.sortByPriceDesc(step2);
        System.out.println(" - відсортовано за ціною (спадання)");
        printProducts(result);

        System.out.println("\nПідсумок за категоріями:");
        List<CategorySummary> summary = ProductTransformer.summarizeByCategory(result);
        System.out.printf("%-14s %8s %10s %14s%n", "Категорія", "Позицій", "Кількість", "Вартість, грн");
        for (CategorySummary s : summary) {
            System.out.printf("%-14s %8d %10d %,14.2f%n", s.category(), s.count(), s.totalQuantity(), s.totalValue());
        }

        System.out.println("\n[1.4] Експорт");
        Path outCsv = OUT.resolve("products_transformed.csv");
        Path outJson = OUT.resolve("products_transformed.json");
        FileService.exportFile(result, outCsv);
        FileService.exportFile(result, outJson);
        writeSummary(summary, OUT.resolve("summary_by_category.csv"));
        System.out.println("Записано: " + outCsv + " (" + Files.size(outCsv) + " байт)");
        System.out.println("Записано: " + outJson + " (" + Files.size(outJson) + " байт)");
        System.out.println("Записано: " + OUT.resolve("summary_by_category.csv"));

        System.out.println("\nПерші рядки out/products_transformed.csv:");
        Files.readAllLines(outCsv).stream().limit(4).forEach(l -> System.out.println("  " + l));
        System.out.println("Перші рядки out/products_transformed.json:");
        Files.readAllLines(outJson).stream().limit(3).forEach(l -> System.out.println("  " + l));

        System.out.println("\n[1.5] Перевірка round-trip (експорт -> повторний імпорт)");
        boolean csvOk = FileService.importFile(outCsv).products().equals(result);
        boolean jsonOk = FileService.importFile(outJson).products().equals(result);
        System.out.println("CSV  round-trip: " + (csvOk ? "ОК, дані ідентичні" : "ПОМИЛКА"));
        System.out.println("JSON round-trip: " + (jsonOk ? "ОК, дані ідентичні" : "ПОМИЛКА"));
    }

    // ===================== ЗАВДАННЯ 2 =====================

    static void task2SerializationAndBenchmark() throws Exception {
        header("ЗАВДАННЯ 2. Серіалізація / десеріалізація + порівняння з текстом");

        System.out.println("\n[2.1] Один об'єкт");
        Product p = new Product(42, "Тестовий товар", "Дім", 1234.56, 7, LocalDate.of(2025, 5, 17));
        System.out.println("Оригінал:            " + p);

        byte[] javaBytes = BinaryCodec.javaSerialize(p);
        Product fromJava = BinaryCodec.javaDeserialize(javaBytes);
        System.out.println("Java Serializable:   " + javaBytes.length + " байт, відновлено == оригінал: " + p.equals(fromJava));

        byte[] customBytes = BinaryCodec.customSerialize(List.of(p));
        Product fromCustom = BinaryCodec.customDeserialize(customBytes).get(0);
        System.out.println("Власний binary:      " + customBytes.length + " байт, відновлено == оригінал: " + p.equals(fromCustom));

        String json = "{\"id\": 42, \"name\": \"Тестовий товар\", \"category\": \"Дім\", \"price\": 1234.56, "
                + "\"quantity\": 7, \"addedDate\": \"2025-05-17\"}";
        String csvRow = "42,Тестовий товар,Дім,1234.56,7,2025-05-17";
        System.out.println("JSON (текст):        " + json.getBytes(StandardCharsets.UTF_8).length + " байт");
        System.out.println("CSV рядок (текст):   " + csvRow.getBytes(StandardCharsets.UTF_8).length + " байт");

        System.out.println("\n[2.2] Вимірювання на колекціях (медіана 7 прогонів після 3 прогрівальних)");
        for (int n : new int[]{1_000, 10_000, 100_000}) {
            List<Product> data = Benchmark.generate(n, 12345L);
            Benchmark.print(n, Benchmark.run(data));
        }
        System.out.println("\nПримітка: результати залежать від ПК та JVM; для звіту важливі співвідношення, а не абсолютні числа.");
    }

    // ===================== ЗАВДАННЯ 3 =====================

    static void task3ValidationAndErrors() {
        header("ЗАВДАННЯ 3. Валідація та обробка помилок");

        System.out.println("\n[3.1] Рядки з помилками не зупиняють імпорт: data/products_invalid.csv");
        try {
            ImportResult r = FileService.importFile(DATA.resolve("products_invalid.csv"));
            System.out.println(r);
            System.out.println("Коректні записи:");
            printProducts(r.products());
            System.out.println("Знайдені помилки:");
            r.errors().forEach(e -> System.out.println("  ✗ " + e));
        } catch (ValidationException e) {
            System.out.println("Критична помилка: " + e.getMessage());
        }

        System.out.println("\n[3.2] Помилки у JSON-елементах: data/errors/mixed_types.json");
        tryImport(DATA.resolve("errors/mixed_types.json"), true);

        System.out.println("\n[3.3] Критичні помилки рівня файлу");
        String[] files = {
                "errors/no_such_file.csv", "errors/empty.csv", "errors/header_only.csv",
                "errors/wrong_header.csv", "errors/broken.json", "errors/not_array.json", "errors/notes.txt"
        };
        for (String f : files) {
            System.out.println("\n> " + f);
            tryImport(DATA.resolve(f), false);
        }

        System.out.println("\n[3.4] Некоректний параметр перетворення");
        try {
            ProductTransformer.applyDiscount(List.of(), "Дім", 150);
        } catch (IllegalArgumentException e) {
            System.out.println("  ✗ " + e.getMessage());
        }

        System.out.println("\n[3.5] Некоректні дані при десеріалізації бінарного формату");
        try {
            BinaryCodec.customDeserialize(new byte[]{0, 0, 0, 5, 1, 2});
        } catch (java.io.IOException e) {
            System.out.println("  ✗ Пошкоджені бінарні дані: " + e.getClass().getSimpleName());
        }
    }

    private static void tryImport(Path path, boolean showProducts) {
        try {
            ImportResult r = FileService.importFile(path);
            System.out.println("  " + r);
            if (showProducts) printProducts(r.products());
            r.errors().forEach(e -> System.out.println("  ✗ " + e));
        } catch (ValidationException e) {
            System.out.println("  ✗ " + e.getMessage());
        }
    }

    // ===================== допоміжне =====================

    private static void writeSummary(List<CategorySummary> summary, Path path) throws Exception {
        List<String> lines = new ArrayList<>();
        lines.add("category,count,totalQuantity,totalValue");
        for (CategorySummary s : summary) {
            lines.add(s.category() + "," + s.count() + "," + s.totalQuantity() + "," + s.totalValue());
        }
        Files.createDirectories(path.getParent());
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    private static void printProducts(List<Product> list) {
        System.out.printf("  %-4s %-28s %-12s %11s %5s  %s%n", "id", "name", "category", "price", "qty", "added");
        for (Product p : list) {
            System.out.printf("  %-4d %-28s %-12s %,11.2f %5d  %s%n",
                    p.id(), cut(p.name(), 28), p.category(), p.price(), p.quantity(), p.addedDate());
        }
    }

    private static String cut(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 1) + "…"; }

    private static void header(String t) {
        System.out.println("\n" + "=".repeat(70));
        System.out.println(t);
        System.out.println("=".repeat(70));
    }
}
