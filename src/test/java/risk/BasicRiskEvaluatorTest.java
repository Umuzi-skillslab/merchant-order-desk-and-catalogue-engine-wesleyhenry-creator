package risk;

import config.RoutingConfig;
import domain.Transaction;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BasicRiskEvaluatorTest {

    private final RoutingConfig config = new RoutingConfig();

    private final BasicRiskEvaluator evaluator =
            new BasicRiskEvaluator(config);

    private Transaction transaction(double amount) {
        return new Transaction(
                amount,
                "FNB",
                Instant.parse("2026-12-02T10:00:00Z")
        );
    }

    @Test
    void amountOf500ShouldBeLowRisk() {
        assertEquals(
                RiskLevel.LOW,
                evaluator.evaluate(transaction(500.00))
        );
    }

    @Test
    void amountOf5000ShouldBeMediumRisk() {
        assertEquals(
                RiskLevel.MEDIUM,
                evaluator.evaluate(transaction(5000.00))
        );
    }

    @Test
    void amountOf15000ShouldBeHighRisk() {
        assertEquals(
                RiskLevel.HIGH,
                evaluator.evaluate(transaction(15000.00))
        );
    }
}