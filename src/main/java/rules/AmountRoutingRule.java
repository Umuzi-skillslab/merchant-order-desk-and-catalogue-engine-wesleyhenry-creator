package rules;

import config.RoutingConfig;
import domain.Transaction;
import providers.ProviderA;
import providers.ProviderB;

import java.math.BigDecimal;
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
        return true;
    }

    @Override
    public RoutingPlan routingPlan(Transaction transaction) {

        Objects.requireNonNull(transaction, "transaction");

        BigDecimal amount = transaction.getAmountDecimal();

        if (amount.compareTo(config.getLowAmountThreshold()) <= 0) {
            return new RoutingPlan(
                    ProviderA.class,
                    ProviderB.class,
                    "Low-amount strategy: Provider A preferred");
        }

        return new RoutingPlan(
                ProviderB.class,
                ProviderA.class,
                "High-amount strategy: Provider B preferred");
    }
}
