package routing;

import domain.Transaction;
import providers.PaymentProvider;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RouteDecision {

    private final PaymentProvider selectedProvider;
    private final String reason;
    private final List<String> appliedRules;
    private final List<String> ruleTrace;
    private final boolean fallbackUsed;

    private final BigDecimal transactionAmount;
    private final String bank;

    /*
     * Original constructor retained for compatibility
     * with existing code and tests.
     */
    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            boolean fallbackUsed) {

        this(
                null,
                selectedProvider,
                reason,
                appliedRules,
                appliedRules,
                fallbackUsed
        );
    }

    /*
     * New constructor includes transaction information
     * and a detailed rule evaluation trace.
     */
    public RouteDecision(
            Transaction transaction,
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            List<String> ruleTrace,
            boolean fallbackUsed) {

        this.transactionAmount = transaction == null
                ? null
                : transaction.getAmountDecimal();

        this.bank = transaction == null
                ? null
                : transaction.getBank();

        this.selectedProvider = selectedProvider;
        this.reason = reason;

        this.appliedRules = appliedRules != null
                ? new ArrayList<>(appliedRules)
                : new ArrayList<>();

        this.ruleTrace = ruleTrace != null
                ? new ArrayList<>(ruleTrace)
                : new ArrayList<>();

        this.fallbackUsed = fallbackUsed;
    }

    public PaymentProvider getSelectedProvider() {
        return selectedProvider;
    }

    public String getReason() {
        return reason;
    }

    public List<String> getAppliedRules() {
        return Collections.unmodifiableList(appliedRules);
    }

    public List<String> getRuleTrace() {
        return Collections.unmodifiableList(ruleTrace);
    }

    public BigDecimal getTransactionAmount() {
        return transactionAmount;
    }

    public String getBank() {
        return bank;
    }

    public boolean isFallbackUsed() {
        return fallbackUsed;
    }
}
