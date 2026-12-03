package domain;

import java.math.BigDecimal;
import java.util.Objects;

public class Product {

    private final int id;
    private final String name;
    private final BigDecimal price;

    // Backward-compatible constructor.
    public Product(int id, String name, double price) {
        this(id, name, BigDecimal.valueOf(price));
    }

    // Preferred constructor for precise monetary values.
    public Product(int id, String name, BigDecimal price) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "name");
        this.price = Objects.requireNonNull(price, "price");

        if (price.signum() < 0) {
            throw new IllegalArgumentException(
                    "Product price cannot be negative.");
        }
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPriceDecimal() {
        return price;
    }

    // Backward-compatible accessor.
    @Deprecated
    public double getPrice() {
        return price.doubleValue();
    }
}
