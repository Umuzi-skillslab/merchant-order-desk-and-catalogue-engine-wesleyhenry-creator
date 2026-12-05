package routing;

import config.RoutingConfig;
import domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import providers.ProviderA;
import providers.ProviderB;
import rules.AmountRoutingRule;
import rules.BankSupportRule;
import rules.FallbackRule;
import rules.RoutingRule;
import java.util.HashSet;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefaultRoutingEngineTest {

    private RoutingConfig config;
    private ProviderA providerA;
    private ProviderB providerB;
    private DefaultRoutingEngine engine;

    @BeforeEach
    void setUp() {
        config = new RoutingConfig();

        // Configure Provider A banks.
        config.setProviderABanks(
                new java.util.HashSet<>(
                        List.of("FNB", "ABSA")
                )
        );

        // Configure Provider B banks.
        config.setProviderBBanks(
                new java.util.HashSet<>(
                        List.of("FNB", "CAPITEC")
                )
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
        assertTrue(decision.getAppliedRules().contains("FallbackRule"));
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
}
