package routing;

import config.RoutingConfig;
import domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import providers.ProviderA;
import providers.ProviderB;
import rules.AbstractRoutingRule;
import rules.AmountRoutingRule;
import rules.BankSupportRule;
import rules.FallbackRule;
import rules.RoutingPlan;
import rules.RoutingRule;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DefaultRoutingEngineTest {

    private RoutingConfig config;
    private ProviderA providerA;
    private ProviderB providerB;
    private DefaultRoutingEngine engine;

    @BeforeEach
    void setUp() {
        config = new RoutingConfig();

        config.setProviderABanks(
                Set.of("FNB", "ABSA")
        );

        config.setProviderBBanks(
                Set.of("FNB", "CAPITEC")
        );

        providerA = new ProviderA();
        providerB = new ProviderB();

        List<RoutingRule> rules = List.of(
                new AmountRoutingRule(1, config),
                new BankSupportRule(2, config),
                new FallbackRule(3, config)
        );

        engine = new DefaultRoutingEngine(
                rules,
                List.of(providerA, providerB),
                config
        );
    }

    private Transaction transaction(double amount, String bank) {
        return new Transaction(
                amount,
                bank,
                Instant.parse("2026-12-02T10:00:00Z")
        );
    }

    // --------------------------------------------------
    // Existing routing tests
    // --------------------------------------------------

    @Test
    void lowAmountShouldSelectProviderA() {
        RouteDecision decision = engine.route(
                transaction(500.00, "FNB")
        );

        assertSame(providerA, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void highAmountShouldSelectProviderB() {
        RouteDecision decision = engine.route(
                transaction(5000.00, "FNB")
        );

        assertSame(providerB, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void unsupportedBankShouldNotSelectProviderOrFallback() {
        RouteDecision decision = engine.route(
                transaction(500.00, "NEDBANK")
        );

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("not supported"));
    }

    @Test
    void unavailablePrimaryShouldUseFallbackProvider() {
        providerA.setAvailable(false);

        RouteDecision decision = engine.route(
                transaction(500.00, "FNB")
        );

        assertSame(providerB, decision.getSelectedProvider());
        assertTrue(decision.isFallbackUsed());
        assertTrue(
                decision.getAppliedRules().contains("FallbackRule")
        );
    }

    @Test
    void unavailablePrimaryAndFallbackShouldReturnNoProvider() {
        providerA.setAvailable(false);
        providerB.setAvailable(false);

        RouteDecision decision = engine.route(
                transaction(500.00, "FNB")
        );

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void bankMatchingShouldIgnoreCapitalization() {
        RouteDecision decision = engine.route(
                transaction(5000.00, "capitec")
        );

        assertSame(providerB, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    // --------------------------------------------------
    // 1. Rule priority order
    // --------------------------------------------------

    @Test
    void rulesShouldExecuteInAscendingPriorityOrder() {

        List<String> executionOrder = new ArrayList<>();

        RecordingRule lowerPriorityNumber =
                new RecordingRule(
                        10,
                        "First",
                        executionOrder
                );

        RecordingRule higherPriorityNumber =
                new RecordingRule(
                        20,
                        "Second",
                        executionOrder
                );

        /*
         * Deliberately provide rules in reverse order.
         * The engine should sort them by priority.
         */
        List<RoutingRule> rules = List.of(
                higherPriorityNumber,
                new BankSupportRule(30, config),
                lowerPriorityNumber,
                new FallbackRule(40, config)
        );

        DefaultRoutingEngine priorityEngine =
                new DefaultRoutingEngine(
                        rules,
                        List.of(providerA, providerB),
                        config
                );

        priorityEngine.route(
                transaction(500.00, "FNB")
        );

        assertEquals(
                List.of("First", "Second"),
                executionOrder
        );
    }

    // --------------------------------------------------
    // 2. Competing routing plans
    // --------------------------------------------------

    @Test
    void firstMatchingRuleByPriorityShouldDetermineRoutingPlan() {

        FirstPlanRule firstRule = new FirstPlanRule(1);
        SecondPlanRule secondRule = new SecondPlanRule(2);

        /*
         * The second rule is deliberately listed first.
         * Priority 1 must win over priority 2.
         */
        List<RoutingRule> rules = List.of(
                secondRule,
                new BankSupportRule(3, config),
                firstRule,
                new FallbackRule(4, config)
        );

        DefaultRoutingEngine competingEngine =
                new DefaultRoutingEngine(
                        rules,
                        List.of(providerA, providerB),
                        config
                );

        RouteDecision decision = competingEngine.route(
                transaction(500.00, "FNB")
        );

        assertSame(
                providerA,
                decision.getSelectedProvider()
        );

        assertTrue(
                decision.getReason().contains("First plan")
        );

        assertFalse(decision.isFallbackUsed());
    }

    // --------------------------------------------------
    // 3. Amount threshold boundaries
    // --------------------------------------------------

    @Test
    void amountExactlyOneThousandShouldSelectProviderA() {

        RouteDecision decision = engine.route(
                transaction(1000.00, "FNB")
        );

        assertSame(providerA, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void amountJustAboveOneThousandShouldSelectProviderB() {

        RouteDecision decision = engine.route(
                transaction(1000.01, "FNB")
        );

        assertSame(providerB, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    // --------------------------------------------------
    // 4. Changed provider bank configuration
    // --------------------------------------------------

    @Test
    void updatedBankConfigurationShouldAffectRouting() {

        RouteDecision beforeUpdate = engine.route(
                transaction(500.00, "NEDBANK")
        );

        assertNull(beforeUpdate.getSelectedProvider());

        // Add NEDBANK to Provider A's supported banks.
        config.setProviderABanks(
                Set.of("FNB", "ABSA", "NEDBANK")
        );

        /*
         * The engine and BankSupportRule share the same
         * RoutingConfig instance, so the change should apply.
         */
        RouteDecision afterUpdate = engine.route(
                transaction(500.00, "NEDBANK")
        );

        assertSame(
                providerA,
                afterUpdate.getSelectedProvider()
        );

        assertFalse(afterUpdate.isFallbackUsed());

        assertTrue(
                afterUpdate.getRuleTrace().contains(
                        "BankSupportRule: MATCH"
                )
        );
    }

    // --------------------------------------------------
    // 5. Audit trace verification
    // --------------------------------------------------

    @Test
    void successfulRoutingShouldRecordCorrectRuleTrace() {

        RouteDecision decision = engine.route(
                transaction(500.00, "FNB")
        );

        assertSame(providerA, decision.getSelectedProvider());

        assertEquals(
                List.of(
                        "AmountRoutingRule: MATCH",
                        "BankSupportRule: MATCH"
                ),
                decision.getRuleTrace()
        );
    }

    @Test
    void rejectedRoutingShouldRecordBankSupportFailure() {

        RouteDecision decision = engine.route(
                transaction(500.00, "NEDBANK")
        );

        assertNull(decision.getSelectedProvider());

        assertEquals(
                List.of(
                        "AmountRoutingRule: MATCH",
                        "BankSupportRule: NO_MATCH"
                ),
                decision.getRuleTrace()
        );

        assertFalse(
                decision.getRuleTrace().contains(
                        "FallbackRule: MATCH"
                )
        );
    }

    @Test
    void fallbackRoutingShouldRecordFallbackEvaluation() {

        providerA.setAvailable(false);

        RouteDecision decision = engine.route(
                transaction(500.00, "FNB")
        );

        assertSame(providerB, decision.getSelectedProvider());
        assertTrue(decision.isFallbackUsed());

        assertEquals(
                List.of(
                        "AmountRoutingRule: MATCH",
                        "BankSupportRule: MATCH",
                        "FallbackRule: MATCH"
                ),
                decision.getRuleTrace()
        );
    }

    // --------------------------------------------------
    // Test-only custom routing rules
    // --------------------------------------------------

    private static class RecordingRule extends AbstractRoutingRule {

        private final String name;
        private final List<String> executionOrder;

        RecordingRule(
                int priority,
                String name,
                List<String> executionOrder) {

            super(priority);
            this.name = name;
            this.executionOrder = executionOrder;
        }

        @Override
        public boolean matches(Transaction transaction) {
            executionOrder.add(name);
            return true;
        }
    }

    private static class FirstPlanRule extends AbstractRoutingRule {

        FirstPlanRule(int priority) {
            super(priority);
        }

        @Override
        public boolean matches(Transaction transaction) {
            return true;
        }

        @Override
        public RoutingPlan routingPlan(Transaction transaction) {
            return new RoutingPlan(
                    ProviderA.class,
                    ProviderB.class,
                    "First plan"
            );
        }
    }

    private static class SecondPlanRule extends AbstractRoutingRule {

        SecondPlanRule(int priority) {
            super(priority);
        }

        @Override
        public boolean matches(Transaction transaction) {
            return true;
        }

        @Override
        public RoutingPlan routingPlan(Transaction transaction) {
            return new RoutingPlan(
                    ProviderB.class,
                    ProviderA.class,
                    "Second plan"
            );
        }
    }
}
