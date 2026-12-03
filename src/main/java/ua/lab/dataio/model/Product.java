package ua.lab.dataio.model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Доменний об'єкт «Товар». Незмінний (record), серіалізований стандартним механізмом Java.
 */
public record Product(int id,
                      String name,
                      String category,
                      double price,
                      int quantity,
                      LocalDate addedDate) implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Загальна вартість залишку на складі. */
    public double totalValue() {
        return price * quantity;
    }
}
