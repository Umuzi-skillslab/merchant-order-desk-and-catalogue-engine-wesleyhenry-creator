package payment;

import java.math.BigDecimal;
import java.util.Objects;

public class PaymentProcessor {

    public boolean processPayment(PaymentMethod method, BigDecimal amount) {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(amount, "amount");

        boolean success = method.processPayment(amount);

        if (success) {
            System.out.println("Payment successful via "
                    + method.getPaymentType());
            System.out.println("Amount: R"
                    + amount.setScale(2, java.math.RoundingMode.HALF_UP)
                    .toPlainString());
        } else {
            System.out.println("Payment failed via "
                    + method.getPaymentType());
        }

        return success;
    }

    // Backward compatibility for existing double-based callers.
    @Deprecated
    public boolean processPayment(PaymentMethod method, double amount) {
        if (!Double.isFinite(amount)) {
            System.out.println("Payment failed: Invalid amount");
            return false;
        }

        return processPayment(method, BigDecimal.valueOf(amount));
    }
}
