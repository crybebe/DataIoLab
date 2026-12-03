package ua.lab.dataio.io;

import ua.lab.dataio.model.Product;
import ua.lab.dataio.validation.ValidationException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Робота з файлами: вибір формату за розширенням, перетворення IO-помилок у зрозумілі повідомлення. */
public final class FileService {

    private FileService() { }

    public static ImportResult importFile(Path path) throws ValidationException {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            if (name.endsWith(".csv")) return CsvCodec.read(r);
            if (name.endsWith(".json")) return JsonCodec.read(r);
            throw new ValidationException("Непідтримуваний формат файлу: " + name + " (потрібно .csv або .json)");
        } catch (NoSuchFileException e) {
            throw new ValidationException("Файл не знайдено: " + path.toAbsolutePath(), e);
        } catch (java.nio.charset.MalformedInputException e) {
            throw new ValidationException("Файл не у кодуванні UTF-8: " + path, e);
        } catch (IOException e) {
            throw new ValidationException("Помилка читання " + path + ": " + e.getMessage(), e);
        }
    }

    public static void exportFile(List<Product> products, Path path) throws ValidationException {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        try {
            if (path.getParent() != null) Files.createDirectories(path.getParent());
            try (Writer w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                if (name.endsWith(".csv")) CsvCodec.write(products, w);
                else if (name.endsWith(".json")) JsonCodec.write(products, w);
                else throw new ValidationException("Непідтримуваний формат експорту: " + name);
            }
        } catch (IOException e) {
            throw new ValidationException("Помилка запису " + path + ": " + e.getMessage(), e);
        }
    }
}
