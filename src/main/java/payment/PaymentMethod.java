package payment;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class PaymentMethod {

    // Preferred payment entry point.
    public final boolean processPayment(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");

        if (!isValidAmount(amount)) {
            System.out.println("Rejected: Amount must be over R0.00");
            return false;
        }

        return doProcess(amount);
    }

    // Temporary compatibility entry point.
    @Deprecated
    public final boolean processPayment(double amount) {
        if (!Double.isFinite(amount)) {
            System.out.println("Rejected: Invalid payment amount");
            return false;
        }

        return processPayment(BigDecimal.valueOf(amount));
    }

    protected boolean isValidAmount(BigDecimal amount) {
        return amount.signum() > 0;
    }

    protected abstract boolean doProcess(BigDecimal amount);

    public abstract String getPaymentType();
}
