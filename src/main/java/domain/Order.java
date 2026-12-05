package domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import payment.PaymentMethod;
import payment.PaymentProcessor;

public class Order {

    private final int id;
    private final Customer customer;
    private final List<OrderItem> items;

    public Order(int id, Customer customer) {
        this.id = id;
        this.customer = Objects.requireNonNull(customer, "customer");
        this.items = new ArrayList<>();
    }

    public void addItem(Product product, int quantity) {
        items.add(new OrderItem(product, quantity));
    }

    public BigDecimal calculateTotalDecimal() {
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem item : items) {
            total = total.add(item.calculateTotalDecimal());
        }

        return total;
    }

    // Backward-compatible method for existing tests and callers.
    @Deprecated
    public double calculateTotal() {
        return calculateTotalDecimal().doubleValue();
    }

    private String formatMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public void printSummary() {
        System.out.println("Order summary");
        System.out.println("========================");
        System.out.println("Customer: " + customer.getName());
        System.out.println("Email: " + customer.getEmail());
        System.out.println("========================");
        System.out.println("Order ID: " + id);
        System.out.println("Items:");

        for (OrderItem item : items) {
            System.out.println(" - " + item.getProduct().getName()
                    + " | x" + item.getQuantity()
                    + " | R" + formatMoney(item.calculateTotalDecimal()));
        }

        System.out.println("========================");
        System.out.println("Total: R" + formatMoney(calculateTotalDecimal()));
        System.out.println("========================");
    }

    public int getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public List<OrderItem> getItems() {
        return items;
    }


    public boolean checkout(PaymentMethod paymentMethod) {
        BigDecimal totalAmount = calculateTotalDecimal();

        boolean paymentSuccessful =
                new PaymentProcessor().processPayment(
                        paymentMethod, totalAmount);

        System.out.println("=========================");

        if (paymentSuccessful) {
            System.out.println("Payment successful.");
            System.out.println("Order Completed!");
            System.out.println("Order ID: " + id);
            System.out.println("Payment Method: "
                    + paymentMethod.getPaymentType());
            System.out.println("Total Amount Paid: R"
                    + formatMoney(totalAmount));
            System.out.println("=========================");
        } else {
            System.out.println("Payment failed. Please try again!");
        }

        return paymentSuccessful;
    }
}