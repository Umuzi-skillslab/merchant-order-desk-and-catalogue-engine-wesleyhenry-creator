package routing;

import config.RoutingConfig;
import domain.Transaction;
import providers.PaymentProvider;
import providers.ProviderA;
import providers.ProviderB;
import rules.RoutingRule;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import rules.FallbackRule;

public class DefaultRoutingEngine implements RoutingEngine {

    private final List<RoutingRule> rules;
    private final List<PaymentProvider> providers;
    private final RoutingConfig config;

    public DefaultRoutingEngine(
            List<RoutingRule> rules,
            List<PaymentProvider> providers,
            RoutingConfig config) {

        this.rules = new ArrayList<>(
                Objects.requireNonNull(rules, "rules"));

        this.rules.sort(Comparator.comparingInt(RoutingRule::priority));

        this.providers = new ArrayList<>(
                Objects.requireNonNull(providers, "providers"));

        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public RouteDecision route(Transaction transaction) {

        Objects.requireNonNull(transaction, "transaction");

        List<String> appliedRules = new ArrayList<>();

        String bank = transaction.getBank()
                .trim()
                .toUpperCase();

        BigDecimal amount = BigDecimal.valueOf(transaction.getAmount());

        // Evaluate rules in ascending priority order.
        for (RoutingRule rule : rules) {
            // Fallback is logged only when the engine actually uses it.
            if (!(rule instanceof FallbackRule) && rule.matches(transaction)) {
                appliedRules.add(rule.getClass().getSimpleName());
            }
        }

        boolean supportedByA = config.getProviderABanks().stream()
                .anyMatch(configuredBank ->
                        configuredBank.equalsIgnoreCase(bank));

        boolean supportedByB = config.getProviderBBanks().stream()
                .anyMatch(configuredBank ->
                        configuredBank.equalsIgnoreCase(bank));

        // Unsupported banks must never trigger fallback.
        if (!supportedByA && !supportedByB) {
            return new RouteDecision(
                    null,
                    "Bank " + bank
                            + " is not supported by Provider A or Provider B. "
                            + "Routing rejected; fallback not permitted.",
                    appliedRules,
                    false
            );
        }

        PaymentProvider providerA = findProvider(ProviderA.class);
        PaymentProvider providerB = findProvider(ProviderB.class);

        boolean lowAmount = amount.compareTo(
                config.getLowAmountThreshold()) <= 0;

        PaymentProvider primary;
        PaymentProvider fallback;

        boolean primarySupportsBank;
        boolean fallbackSupportsBank;

        if (lowAmount) {
            primary = providerA;
            fallback = providerB;
            primarySupportsBank = supportedByA;
            fallbackSupportsBank = supportedByB;
        } else {
            primary = providerB;
            fallback = providerA;
            primarySupportsBank = supportedByB;
            fallbackSupportsBank = supportedByA;
        }

        String primaryName = lowAmount
                ? "Provider A"
                : "Provider B";

        String fallbackName = lowAmount
                ? "Provider B"
                : "Provider A";

        // Attempt normal primary routing first.
        if (primary != null
                && primarySupportsBank
                && primary.isAvailable()) {

            appliedRules.add("PrimaryProviderSelection");

            return new RouteDecision(
                    primary,
                    primaryName + " selected because transaction amount R"
                            + amount + (lowAmount
                            ? " is at or below "
                            : " is above ")
                            + config.getLowAmountThreshold()
                            + " and the bank is supported.",
                    appliedRules,
                    false
            );
        }

        String primaryFailureReason;

        if (!primarySupportsBank) {
            primaryFailureReason = primaryName
                    + " does not support bank " + bank;
        } else if (primary == null) {
            primaryFailureReason = primaryName
                    + " is not configured";
        } else {
            primaryFailureReason = primaryName
                    + " is currently unavailable";
        }

        // Fallback is permitted only for a supported bank.
        if (fallback != null
                && fallbackSupportsBank
                && fallback.isAvailable()) {

            appliedRules.add("FallbackRule");

            return new RouteDecision(
                    fallback,
                    primaryFailureReason
                            + ". Fallback engaged: "
                            + fallbackName
                            + " supports bank " + bank
                            + " and is available.",
                    appliedRules,
                    true
            );
        }

        return new RouteDecision(
                null,
                primaryFailureReason
                        + ". No eligible fallback provider is available "
                        + "for bank " + bank + ".",
                appliedRules,
                false
        );
    }

    private PaymentProvider findProvider(
            Class<? extends PaymentProvider> providerType) {

        return providers.stream()
                .filter(provider -> providerType.isInstance(provider))
                .findFirst()
                .orElse(null);
    }
}
