package rules;

import config.RoutingConfig;
import domain.Transaction;

import java.util.Objects;

public class FallbackRule extends AbstractRoutingRule {

    private final BankSupportRule bankSupportRule;

    public FallbackRule(int priority, RoutingConfig config) {
        super(priority);
        Objects.requireNonNull(config, "config");
        this.bankSupportRule = new BankSupportRule(priority, config);
    }

    @Override
    public boolean matches(Transaction transaction) {

        Objects.requireNonNull(transaction, "transaction");

        return bankSupportRule.matches(transaction);
    }
}
