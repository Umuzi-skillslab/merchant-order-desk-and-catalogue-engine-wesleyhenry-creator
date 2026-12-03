package domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public class Transaction {

    private final BigDecimal amount;
    private final String bank;
    private final Instant timestamp;

    // Backward-compatible constructor for existing callers and tests.
    public Transaction(double amount, String bank, Instant timestamp) {
        this(BigDecimal.valueOf(amount), bank, timestamp);
    }

    // Preferred constructor for monetary values.
    public Transaction(BigDecimal amount, String bank, Instant timestamp) {
        this.amount = Objects.requireNonNull(amount, "amount");

        if (amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Transaction amount must be greater than zero");
        }

        this.bank = Objects.requireNonNull(bank, "bank");
        this.timestamp = Objects.requireNonNull(timestamp, "timestamp");
    }

    // Preferred precise accessor.
    public BigDecimal getAmountDecimal() {
        return amount;
    }

    // Compatibility accessor: existing double-based code still compiles.
    @Deprecated
    public double getAmount() {
        return amount.doubleValue();
    }

    public String getBank() {
        return bank;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
