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
        this.config = Objects.requireNonNull(config);
    }

    @Override
    public boolean matches(Transaction transaction) {
        Objects.requireNonNull(transaction);

        return transaction.getAmountDecimal()
                .compareTo(config.getLowAmountThreshold()) <= 0;
    }

    @Override
    public RoutingPlan routingPlan(Transaction transaction) {
        BigDecimal amount = transaction.getAmountDecimal();

        if (amount.compareTo(config.getLowAmountThreshold()) <= 0) {
            return new RoutingPlan(
                    ProviderA.class,
                    ProviderB.class,
                    "Low-amount routing strategy");
        }

        return new RoutingPlan(
                ProviderB.class,
                ProviderA.class,
                "High-amount routing strategy");
    }
}
