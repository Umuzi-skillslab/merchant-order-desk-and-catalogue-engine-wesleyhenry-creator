package routing;

import providers.PaymentProvider;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DecisionLogger {

    public void log(RouteDecision decision) {

        if (decision == null) {
            throw new IllegalArgumentException(
                    "Route decision cannot be null");
        }

        PaymentProvider selectedProvider =
                decision.getSelectedProvider();

        String provider = selectedProvider == null
                ? "NONE"
                : selectedProvider.getClass().getSimpleName();

        BigDecimal amount = decision.getTransactionAmount();

        String formattedAmount = amount == null
                ? "NOT_PROVIDED"
                : "R" + amount.setScale(
                2, RoundingMode.HALF_UP);

        String bank = decision.getBank() == null
                ? "NOT_PROVIDED"
                : decision.getBank();

        System.out.println("========== ROUTE DECISION ==========");
        System.out.println("Transaction amount: " + formattedAmount);
        System.out.println("Bank: " + bank);

        System.out.println("Rules evaluated:");

        if (decision.getRuleTrace().isEmpty()) {
            System.out.println("No detailed rule trace available.");
        } else {
            for (String trace : decision.getRuleTrace()) {
                System.out.println(" - " + trace);
            }
        }

        System.out.println("Selected provider: " + provider);
        System.out.println("Fallback used: " + decision.isFallbackUsed());
        System.out.println("Reason: " + decision.getReason());
        System.out.println("====================================");
    }
}
