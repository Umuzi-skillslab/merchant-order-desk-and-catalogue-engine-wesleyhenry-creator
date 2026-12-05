package routing;

public class DecisionLogger {

    public void log(RouteDecision decision) {
        String provider = decision.getSelectedProvider() == null
                ? "NONE"
                : decision.getSelectedProvider().getClass().getSimpleName();

        System.out.println(
                "[RouteDecision]"
                        + " provider=" + provider
                        + " reason=\"" + decision.getReason() + "\""
                        + " appliedRules=" + decision.getAppliedRules()
                        + " fallback=" + decision.isFallbackUsed()
        );
    }
}
