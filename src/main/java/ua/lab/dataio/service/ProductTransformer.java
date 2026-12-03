package ua.lab.dataio.service;

import ua.lab.dataio.model.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Перетворення колекції: знижка, фільтрація, сортування, агрегація. Вихідний список не змінюється. */
public final class ProductTransformer {

    private ProductTransformer() { }

    public record CategorySummary(String category, long count, int totalQuantity, double totalValue) { }

    /** Знижка у відсотках на товари вказаної категорії (без урахування регістру). */
    public static List<Product> applyDiscount(List<Product> in, String category, double percent) {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("Знижка має бути в межах 0..100, отримано " + percent);
        }
        return in.stream()
                .map(p -> p.category().equalsIgnoreCase(category)
                        ? new Product(p.id(), p.name(), p.category(), round2(p.price() * (1 - percent / 100)),
                                      p.quantity(), p.addedDate())
                        : p)
                .collect(Collectors.toList());
    }

    public static List<Product> onlyInStock(List<Product> in) {
        return in.stream().filter(p -> p.quantity() > 0).collect(Collectors.toList());
    }

    public static List<Product> sortByPriceDesc(List<Product> in) {
        return in.stream()
                .sorted(Comparator.comparingDouble(Product::price).reversed().thenComparingInt(Product::id))
                .collect(Collectors.toList());
    }

    public static List<CategorySummary> summarizeByCategory(List<Product> in) {
        Map<String, List<Product>> grouped = in.stream()
                .collect(Collectors.groupingBy(Product::category, TreeMap::new, Collectors.toList()));
        return grouped.entrySet().stream()
                .map(e -> new CategorySummary(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().mapToInt(Product::quantity).sum(),
                        round2(e.getValue().stream().mapToDouble(Product::totalValue).sum())))
                .collect(Collectors.toList());
    }

    static double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
