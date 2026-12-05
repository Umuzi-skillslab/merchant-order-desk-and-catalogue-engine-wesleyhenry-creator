package rules;

import providers.PaymentProvider;

public class RoutingPlan {

    private final Class<? extends PaymentProvider> primaryProvider;
    private final Class<? extends PaymentProvider> fallbackProvider;
    private final String description;

    public RoutingPlan(
            Class<? extends PaymentProvider> primaryProvider,
            Class<? extends PaymentProvider> fallbackProvider,
            String description) {

        this.primaryProvider = primaryProvider;
        this.fallbackProvider = fallbackProvider;
        this.description = description;
    }

    public Class<? extends PaymentProvider> getPrimaryProvider() {
        return primaryProvider;
    }

    public Class<? extends PaymentProvider> getFallbackProvider() {
        return fallbackProvider;
    }

    public String getDescription() {
        return description;
    }
}