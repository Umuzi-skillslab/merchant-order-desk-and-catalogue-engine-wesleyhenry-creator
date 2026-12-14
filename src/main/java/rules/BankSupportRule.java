package rules;

import config.RoutingConfig;
import domain.Transaction;
import providers.PaymentProvider;
import providers.ProviderA;
import providers.ProviderB;

import java.util.Objects;
import java.util.Set;

public class BankSupportRule extends AbstractRoutingRule {

    private final RoutingConfig config;

    public BankSupportRule(int priority, RoutingConfig config) {
        super(priority);
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public boolean matches(Transaction transaction) {

        Objects.requireNonNull(transaction, "transaction");

        String bank = transaction.getBank().trim();

        return isSupported(config.getProviderABanks(), bank)
                || isSupported(config.getProviderBBanks(), bank);
    }

    public boolean supportsProvider(
            Class<? extends PaymentProvider> providerType,
            Transaction transaction) {

        Objects.requireNonNull(providerType, "providerType");
        Objects.requireNonNull(transaction, "transaction");

        String bank = transaction.getBank().trim();

        if (providerType.equals(ProviderA.class)) {
            return isSupported(config.getProviderABanks(), bank);
        }

        if (providerType.equals(ProviderB.class)) {
            return isSupported(config.getProviderBBanks(), bank);
        }

        return false;
    }

    private boolean isSupported(Set<String> banks, String bank) {

        return banks.stream()
                .filter(Objects::nonNull)
                .anyMatch(configuredBank ->
                        configuredBank.trim().equalsIgnoreCase(bank));
    }
}
