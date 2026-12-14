package routing;

import config.RoutingConfig;
import domain.Transaction;
import providers.PaymentProvider;
import rules.RoutingPlan;
import rules.RoutingRule;
import rules.BankSupportRule;
import rules.FallbackRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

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

        this.rules.sort(
                Comparator.comparingInt(RoutingRule::priority));

        this.providers = new ArrayList<>(
                Objects.requireNonNull(providers, "providers"));

        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public RouteDecision route(Transaction transaction) {

        Objects.requireNonNull(transaction, "transaction");

        List<String> appliedRules = new ArrayList<>();

        BankSupportRule bankRule = rules.stream()
                .filter(BankSupportRule.class::isInstance)
                .map(BankSupportRule.class::cast)
                .findFirst()
                .orElse(null);

        if (bankRule == null || !bankRule.matches(transaction)) {
            return new RouteDecision(
                    null,
                    "Bank " + transaction.getBank()
                            + " is not supported by configured providers. "
                            + "Routing rejected; fallback not permitted.",
                    appliedRules,
                    false);
        }

        appliedRules.add(bankRule.getClass().getSimpleName());

        RoutingPlan plan = null;

        for (RoutingRule rule : rules) {

            if (rule instanceof BankSupportRule
                    || rule instanceof FallbackRule) {
                continue;
            }

            if (rule.matches(transaction)) {
                appliedRules.add(rule.getClass().getSimpleName());

                RoutingPlan candidate =
                        rule.routingPlan(transaction);

                if (candidate != null && plan == null) {
                    plan = candidate;
                }
            }
        }

        if (plan == null || plan.getPrimaryProvider() == null) {
            return new RouteDecision(
                    null,
                    "No routing rule produced a provider selection.",
                    appliedRules,
                    false);
        }

        PaymentProvider primary =
                findProvider(plan.getPrimaryProvider());

        if (primary != null
                && primary.isAvailable()
                && bankRule.supportsProvider(
                plan.getPrimaryProvider(), transaction)) {

            return new RouteDecision(
                    primary,
                    plan.getDescription()
                            + ". Primary provider selected.",
                    appliedRules,
                    false);
        }

        FallbackRule fallbackRule = rules.stream()
                .filter(FallbackRule.class::isInstance)
                .map(FallbackRule.class::cast)
                .findFirst()
                .orElse(null);

        if (fallbackRule == null
                || !fallbackRule.matches(transaction)
                || plan.getFallbackProvider() == null) {

            return new RouteDecision(
                    null,
                    "Primary provider is unavailable or ineligible. "
                            + "Fallback is not permitted.",
                    appliedRules,
                    false);
        }

        PaymentProvider fallback =
                findProvider(plan.getFallbackProvider());

        if (fallback != null
                && fallback.isAvailable()
                && bankRule.supportsProvider(
                plan.getFallbackProvider(), transaction)) {

            appliedRules.add(fallbackRule.getClass().getSimpleName());

            return new RouteDecision(
                    fallback,
                    plan.getDescription()
                            + ". Primary unavailable or ineligible; "
                            + "fallback provider selected.",
                    appliedRules,
                    true);
        }

        return new RouteDecision(
                null,
                "Primary provider and fallback provider are "
                        + "unavailable or ineligible.",
                appliedRules,
                false);
    }

    private PaymentProvider findProvider(
            Class<? extends PaymentProvider> providerType) {

        return providers.stream()
                .filter(providerType::isInstance)
                .findFirst()
                .orElse(null);
    }
}
