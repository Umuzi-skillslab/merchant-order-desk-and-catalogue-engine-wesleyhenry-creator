package domain;

import java.math.BigDecimal;
import java.util.Objects;

public class OrderItem {

    private final Product product;
    private final int quantity;

    public OrderItem(Product product, int quantity) {
        this.product = Objects.requireNonNull(product, "product");

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        this.quantity = quantity;
    }

    public BigDecimal calculateTotalDecimal() {
        return product.getPriceDecimal()
                .multiply(BigDecimal.valueOf(quantity));
    }

    // Backward compatibility for existing code/tests.
    @Deprecated
    public double calculateTotal() {
        return calculateTotalDecimal().doubleValue();
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }
}
