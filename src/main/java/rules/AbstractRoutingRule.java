package rules;

public abstract class AbstractRoutingRule implements RoutingRule {

    protected final int priority;

    protected AbstractRoutingRule(int priority) {
        this.priority = priority;
    }

    @Override
    public int priority() {
        return priority;
    }
}