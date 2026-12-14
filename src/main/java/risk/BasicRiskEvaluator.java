package risk;

import config.RoutingConfig;
import domain.Transaction;

import java.math.BigDecimal;
import java.util.Objects;

public class BasicRiskEvaluator implements RiskEvaluator {

    private final RoutingConfig config;

    public BasicRiskEvaluator(RoutingConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public RiskLevel evaluate(Transaction transaction) {

        Objects.requireNonNull(transaction, "transaction");

        BigDecimal amount = transaction.getAmountDecimal();

        if (amount.compareTo(config.getLowRiskLimit()) <= 0) {
            return RiskLevel.LOW;
        }

        if (amount.compareTo(config.getMediumRiskLimit()) <= 0) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.HIGH;
    }
}
