package rules;

import config.RoutingConfig;
import domain.Transaction;

import java.util.Objects;

public class AmountRoutingRule extends AbstractRoutingRule {

    private final RoutingConfig config;

    public AmountRoutingRule(int priority, RoutingConfig config) {
        super(priority);
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public boolean matches(Transaction transaction) {
        Objects.requireNonNull(transaction, "transaction");

        return transaction.getAmount()
                <= config.getLowAmountThreshold().doubleValue();
    }
}