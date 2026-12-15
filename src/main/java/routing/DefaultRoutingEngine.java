package routing;

import config.RoutingConfig;
import domain.Transaction;
import providers.PaymentProvider;
import rules.BankSupportRule;
import rules.FallbackRule;
import rules.RoutingPlan;
import rules.RoutingRule;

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

        // Lower priority numbers execute first.
        this.rules.sort(
                Comparator.comparingInt(RoutingRule::priority));

        this.providers = new ArrayList<>(
                Objects.requireNonNull(providers, "providers"));

        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public RouteDecision route(Transaction transaction) {

        Objects.requireNonNull(transaction, "transaction");

        // Stores the names of rules that were evaluated.
        List<String> appliedRules = new ArrayList<>();

        // Stores the result of each actual rule evaluation.
        List<String> ruleTrace = new ArrayList<>();

        BankSupportRule bankRule = null;
        RoutingPlan selectedPlan = null;

        /*
         * Evaluate normal routing rules in priority order.
         * FallbackRule is evaluated separately, only when needed.
         */
        for (RoutingRule rule : rules) {

            if (rule instanceof FallbackRule) {
                continue;
            }

            boolean matched = rule.matches(transaction);

            String ruleName = rule.getClass().getSimpleName();

            appliedRules.add(ruleName);

            ruleTrace.add(
                    ruleName + ": "
                            + (matched ? "MATCH" : "NO_MATCH"));

            if (rule instanceof BankSupportRule) {

                bankRule = (BankSupportRule) rule;

                if (!matched) {
                    return createDecision(
                            transaction,
                            null,
                            "Bank " + transaction.getBank()
                                    + " is not supported by configured providers. "
                                    + "Routing rejected; fallback not permitted.",
                            appliedRules,
                            ruleTrace,
                            false
                    );
                }

                continue;
            }

            /*
             * The first matching rule that produces a routing plan
             * determines the primary and fallback providers.
             */
            if (matched && selectedPlan == null) {

                RoutingPlan candidate =
                        rule.routingPlan(transaction);

                if (candidate != null) {
                    selectedPlan = candidate;
                }
            }
        }

        if (bankRule == null) {
            return createDecision(
                    transaction,
                    null,
                    "Bank support validation rule is missing.",
                    appliedRules,
                    ruleTrace,
                    false
            );
        }

        if (selectedPlan == null
                || selectedPlan.getPrimaryProvider() == null) {

            return createDecision(
                    transaction,
                    null,
                    "No matching routing rule produced a routing plan.",
                    appliedRules,
                    ruleTrace,
                    false
            );
        }

        // Resolve the primary provider using the routing plan.
        PaymentProvider primary =
                findProvider(selectedPlan.getPrimaryProvider());

        boolean primaryEligible =
                primary != null
                        && primary.isAvailable()
                        && bankRule.supportsProvider(
                        selectedPlan.getPrimaryProvider(),
                        transaction);

        if (primaryEligible) {
            return createDecision(
                    transaction,
                    primary,
                    selectedPlan.getDescription()
                            + ". Primary provider selected.",
                    appliedRules,
                    ruleTrace,
                    false
            );
        }

        /*
         * Evaluate fallback only when the primary provider
         * is unavailable or ineligible.
         */
        FallbackRule fallbackRule = rules.stream()
                .filter(FallbackRule.class::isInstance)
                .map(FallbackRule.class::cast)
                .findFirst()
                .orElse(null);

        if (fallbackRule == null) {
            return createDecision(
                    transaction,
                    null,
                    "Primary provider unavailable or ineligible. "
                            + "No fallback rule configured.",
                    appliedRules,
                    ruleTrace,
                    false
            );
        }

        boolean fallbackMatched =
                fallbackRule.matches(transaction);

        appliedRules.add("FallbackRule");

        ruleTrace.add(
                "FallbackRule: "
                        + (fallbackMatched ? "MATCH" : "NO_MATCH"));

        if (!fallbackMatched
                || selectedPlan.getFallbackProvider() == null) {

            return createDecision(
                    transaction,
                    null,
                    "Fallback rule did not permit an alternative provider.",
                    appliedRules,
                    ruleTrace,
                    false
            );
        }

        // Resolve fallback provider using the same routing plan.
        PaymentProvider fallback =
                findProvider(selectedPlan.getFallbackProvider());

        boolean fallbackEligible =
                fallback != null
                        && fallback.isAvailable()
                        && bankRule.supportsProvider(
                        selectedPlan.getFallbackProvider(),
                        transaction);

        if (fallbackEligible) {
            return createDecision(
                    transaction,
                    fallback,
                    selectedPlan.getDescription()
                            + ". Primary unavailable or ineligible; "
                            + "fallback provider selected.",
                    appliedRules,
                    ruleTrace,
                    true
            );
        }

        return createDecision(
                transaction,
                null,
                "Primary and fallback providers are unavailable "
                        + "or ineligible.",
                appliedRules,
                ruleTrace,
                false
        );
    }

    /*
     * Centralised decision creation ensures every return path
     * includes the transaction, applied rules and detailed trace.
     */
    private RouteDecision createDecision(
            Transaction transaction,
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            List<String> ruleTrace,
            boolean fallbackUsed) {

        return new RouteDecision(
                transaction,
                selectedProvider,
                reason,
                appliedRules,
                ruleTrace,
                fallbackUsed
        );
    }

    private PaymentProvider findProvider(
            Class<? extends PaymentProvider> providerType) {

        return providers.stream()
                .filter(providerType::isInstance)
                .findFirst()
                .orElse(null);
    }
}
