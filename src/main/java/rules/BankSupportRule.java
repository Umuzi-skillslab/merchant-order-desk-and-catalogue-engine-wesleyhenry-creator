package rules;

import config.RoutingConfig;
import domain.Transaction;

import java.util.Objects;

public class BankSupportRule extends AbstractRoutingRule {

    private final RoutingConfig config;

    public BankSupportRule(int priority, RoutingConfig config) {
        super(priority);
        this.config = Objects.requireNonNull(config);
    }

    @Override
    public boolean matches(Transaction transaction) {
        Objects.requireNonNull(transaction, "transaction");

        String bank = transaction.getBank().trim();

        return config.getProviderABanks().stream()
                .anyMatch(configuredBank ->
                        configuredBank.equalsIgnoreCase(bank))
                || config.getProviderBBanks().stream()
                .anyMatch(configuredBank ->
                        configuredBank.equalsIgnoreCase(bank));
    }
}