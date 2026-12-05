package rules;

import config.RoutingConfig;
import domain.Transaction;

import java.util.Objects;

public class FallbackRule extends AbstractRoutingRule {

    private final RoutingConfig config;

    public FallbackRule(int priority, RoutingConfig config) {
        super(priority);
        this.config = Objects.requireNonNull(config);
    }

    @Override
    public boolean matches(Transaction transaction) {
        Objects.requireNonNull(transaction, "transaction");

        String bank = transaction.getBank().trim();

        boolean supportedByA = config.getProviderABanks().stream()
                .anyMatch(configuredBank ->
                        configuredBank.equalsIgnoreCase(bank));

        boolean supportedByB = config.getProviderBBanks().stream()
                .anyMatch(configuredBank ->
                        configuredBank.equalsIgnoreCase(bank));

        return supportedByA || supportedByB;
    }
}