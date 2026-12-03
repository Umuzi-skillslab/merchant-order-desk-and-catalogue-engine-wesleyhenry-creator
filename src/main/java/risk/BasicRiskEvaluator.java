package risk;

import domain.Transaction;

import java.util.Objects;

public class BasicRiskEvaluator implements RiskEvaluator {

    private static final double LOW_RISK_LIMIT = 1_000.00;
    private static final double MEDIUM_RISK_LIMIT = 10_000.00;

    @Override
    public RiskLevel evaluate(Transaction transaction) {
        Objects.requireNonNull(transaction, "transaction");

        double amount = transaction.getAmount();

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Transaction amount must be greater than zero");
        }

        if (amount <= LOW_RISK_LIMIT) {
            return RiskLevel.LOW;
        }

        if (amount <= MEDIUM_RISK_LIMIT) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.HIGH;
    }
}