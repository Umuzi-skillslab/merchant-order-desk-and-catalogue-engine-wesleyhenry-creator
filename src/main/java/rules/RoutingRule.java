package rules;

import domain.Transaction;

public interface RoutingRule {

    boolean matches(Transaction transaction);

    int priority();

    default RoutingPlan routingPlan(Transaction transaction) {
        return null;
    }
}
