package app;

import config.RoutingConfig;
import domain.Customer;
import domain.Order;
import domain.Product;
import domain.Transaction;
import payment.CardPayment;
import payment.PaymentMethod;
import providers.PaymentProvider;
import providers.ProviderA;
import providers.ProviderB;
import risk.BasicRiskEvaluator;
import risk.RiskEvaluator;
import risk.RiskLevel;
import routing.DecisionLogger;
import routing.DefaultRoutingEngine;
import routing.RouteDecision;
import routing.RoutingEngine;
import rules.AmountRoutingRule;
import rules.BankSupportRule;
import rules.FallbackRule;
import rules.RoutingRule;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public class PayNestApplication {

    public static void main(String[] args) {

        // Existing PayNest order and checkout demonstration.
        demonstrateCheckout();

        // Capstone 3 payment routing demonstration.
        demonstrateRouting();
    }

    private static void demonstrateCheckout() {

        System.out.println("\n========== ORDER CHECKOUT ==========");

        Product laptop = new Product(1, "Laptop", 12000);
        Product mouse = new Product(2, "Mouse", 200);
        Product headphones = new Product(3, "Headphones", 1500);

        Customer customer = new Customer(
                1,
                "Wesley Henry",
                "wesleyhenry@umuzi.org"
        );

        Order order = new Order(1, customer);

        order.addItem(laptop, 1);
        order.addItem(mouse, 2);
        order.addItem(headphones, 5);

        order.printSummary();

        PaymentMethod paymentMethod = new CardPayment();
        order.checkout(paymentMethod);
    }

    private static void demonstrateRouting() {

        System.out.println("\n========== PAYMENT ROUTING DEMO ==========");

        // 1. Configure provider bank support and amount threshold.
        RoutingConfig config = new RoutingConfig();

        config.setLowAmountThreshold(new BigDecimal("1000.00"));

        config.setProviderABanks(
                Set.of("FNB", "ABSA")
        );

        config.setProviderBBanks(
                Set.of("FNB", "CAPITEC")
        );

        // 2. Create providers.
        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();

        List<PaymentProvider> providers = List.of(
                providerA,
                providerB
        );

        // 3. Configure routing rules.
        List<RoutingRule> rules = List.of(
                new AmountRoutingRule(1, config),
                new BankSupportRule(2, config),
                new FallbackRule(3, config)
        );

        // 4. Create the routing and risk services.
        RoutingEngine routingEngine = new DefaultRoutingEngine(
                rules,
                providers,
                config
        );

        BasicRiskEvaluator riskEvaluator = new BasicRiskEvaluator(config);
        DecisionLogger decisionLogger = new DecisionLogger();

        // Scenario 1: Low-value transaction.
        runScenario(
                "LOW-VALUE TRANSACTION",
                new Transaction(
                        500.00,
                        "FNB",
                        Instant.now()
                ),
                riskEvaluator,
                routingEngine,
                decisionLogger
        );

        // Scenario 2: High-value transaction.
        runScenario(
                "HIGH-VALUE TRANSACTION",
                new Transaction(
                        15000.00,
                        "CAPITEC",
                        Instant.now()
                ),
                riskEvaluator,
                routingEngine,
                decisionLogger
        );

        // Scenario 3: Unsupported bank.
        runScenario(
                "UNSUPPORTED BANK",
                new Transaction(
                        500.00,
                        "NEDBANK",
                        Instant.now()
                ),
                riskEvaluator,
                routingEngine,
                decisionLogger
        );

        // Scenario 4: Provider A unavailable; Provider B is fallback.
        providerA.setAvailable(false);

        runScenario(
                "FALLBACK TRANSACTION",
                new Transaction(
                        500.00,
                        "FNB",
                        Instant.now()
                ),
                riskEvaluator,
                routingEngine,
                decisionLogger
        );

        // Restore provider availability.
        providerA.setAvailable(true);

        System.out.println("\n========== ROUTING DEMO COMPLETE ==========");
    }

    private static void runScenario(
            String scenario,
            Transaction transaction,
            RiskEvaluator riskEvaluator,
            RoutingEngine routingEngine,
            DecisionLogger decisionLogger) {

        System.out.println("\n--- " + scenario + " ---");

        // Evaluate risk before selecting a payment provider.
        RiskLevel riskLevel = riskEvaluator.evaluate(transaction);

        System.out.println("Transaction amount: R" + transaction.getAmount());
        System.out.println("Bank: " + transaction.getBank());
        System.out.println("Risk level: " + riskLevel);

        // Select a provider without processing the payment.
        RouteDecision decision = routingEngine.route(transaction);

        // Record the routing decision for audit purposes.
        decisionLogger.log(decision);
    }
}
