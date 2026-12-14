package rules;

import providers.PaymentProvider;

import java.util.Objects;

public class RoutingPlan {

    private final Class<? extends PaymentProvider> primaryProvider;
    private final Class<? extends PaymentProvider> fallbackProvider;
    private final String description;

    public RoutingPlan(
            Class<? extends PaymentProvider> primaryProvider,
            Class<? extends PaymentProvider> fallbackProvider,
            String description) {

        this.primaryProvider = Objects.requireNonNull(
                primaryProvider, "primaryProvider");

        this.fallbackProvider = fallbackProvider;

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Routing description cannot be blank");
        }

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
