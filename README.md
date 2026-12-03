# PayNest Commerce Kernel

PayNest is a Java-based commerce and payment demonstration application designed for small South African merchants.

The project combines lightweight order management with a configurable payment-routing subsystem. It demonstrates object-oriented programming, interface-based payment abstraction, rule-driven routing, transaction risk evaluation, provider selection, fallback processing, and audit logging.

## Overview

This application allows a merchant to:

- Create and manage products.
- Create and store customer details.
- Build orders for customers.
- Add products with quantities to orders.
- Calculate line totals and grand totals.
- Print clear order summaries.
- Process payments using different payment methods.
- Evaluate transaction risk before routing.
- Route transactions between payment providers.
- Execute payment processing through the selected provider.
- Attempt fallback processing when the primary provider fails or is unavailable.
- Record routing decisions and processing outcomes for audit purposes.

The implementation focuses on maintainability and extensibility while keeping the business logic simple and readable.

## Features

### Product Management

- Store product ID, name, and price.
- Calculate product totals based on quantity.
- Keep pricing logic separate from order logic.
- Use `BigDecimal` for monetary calculations to avoid floating-point precision issues.

### Customer Management

- Create customer accounts with ID, name, and email.
- Associate customers with orders.

### Order Management

- Create orders for customers.
- Add products to orders with quantities.
- Calculate total costs automatically.
- Print formatted summaries for checkout.
- Validate that quantity values are greater than zero.
- Use decimal-based calculations for order totals.

### Payment Handling

The project uses a `PaymentMethod` **interface** to provide a common contract for different payment implementations.

Supported payment methods include:

- `CardPayment`
- `EftPayment`
- `WalletPayment`
- `PayJustNowPayment`

The interface provides shared default behaviour for:

- Payment amount validation.
- Payment execution.
- A consistent payment-processing contract.

Each concrete payment class implements its own `doProcess(BigDecimal amount)` behaviour and supplies its payment type.

This design follows interface-based programming and runtime polymorphism. The checkout process depends on the `PaymentMethod` interface rather than individual payment implementations.

Using an interface also allows additional payment methods to be introduced without changing the existing checkout logic.

### Payment Provider Routing

The routing subsystem is responsible for selecting a payment provider and executing the transaction through that provider.

Supported providers:

- `ProviderA`
- `ProviderB`

Routing decisions consider:

- Transaction amount.
- Supported bank identifiers.
- Provider availability.
- Routing-rule priority.
- Provider eligibility.
- Fallback eligibility.
- Payment-processing results.

The default low-amount threshold is R1,000.00.

| Condition | Routing behaviour |
|---|---|
| Amount at or below R1,000 | Prefer Provider A |
| Amount above R1,000 | Prefer Provider B |
| Bank unsupported by both providers | Reject routing |
| Primary provider unavailable | Attempt an eligible fallback |
| Primary provider processing fails | Attempt an eligible fallback |
| No eligible provider available | Return an unsuccessful routing result |

Unsupported banks are rejected rather than silently routed to an unrelated provider.

#### Provider Processing Flow

Provider selection and payment execution are treated as separate stages within the routing engine.

The routing process follows this sequence:

1. Receive a transaction.
2. Validate the transaction details.
3. Evaluate transaction risk.
4. Evaluate routing rules in priority order.
5. Determine which providers support the transaction's bank.
6. Check provider availability.
7. Select the highest-priority eligible provider.
8. Execute payment processing through the selected provider.
9. If processing fails or the provider is unavailable, evaluate fallback eligibility.
10. Attempt processing through an eligible fallback provider.
11. Record the final result and routing history.

The routing engine returns a decision containing the selected provider and the outcome of processing.

A successful provider selection does not automatically mean the payment succeeded. The final result depends on the provider's processing response.

### Rule-Driven Routing

The routing subsystem separates routing policy from the routing engine.

Routing rules define the conditions under which a provider may be selected.

The `RoutingRule` interface defines the common rule contract, including:

- `matches(Transaction transaction)` — determines whether a rule applies.
- `priority()` — determines the order in which rules are evaluated.

Rules are evaluated in priority order so that important routing conditions are considered before lower-priority conditions.

The routing subsystem includes:

| Rule | Responsibility |
|---|---|
| `AmountRoutingRule` | Evaluates transaction amount against configured routing thresholds |
| `BankSupportRule` | Determines whether a provider supports the transaction's bank |
| `FallbackRule` | Determines whether an alternative provider is eligible for fallback processing |

The `RoutingConfig` class stores configurable routing settings, including:

- Low-amount threshold.
- Provider A supported banks.
- Provider B supported banks.

This keeps routing configuration separate from the routing engine and makes routing policies easier to maintain.

The design aims to avoid embedding provider-selection decisions directly into the routing engine. New routing rules and providers can be introduced without rewriting the entire routing process.

### Transaction Risk Evaluation

The risk subsystem evaluates transactions before provider selection.

The `BasicRiskEvaluator` uses transaction amount to assign a risk level.

| Transaction amount | Risk level |
|---|---|
| Up to R1,000 | LOW |
| Above R1,000 up to R10,000 | MEDIUM |
| Above R10,000 | HIGH |

Transactions must have an amount greater than zero.

Risk levels:

- `LOW`
- `MEDIUM`
- `HIGH`

The `RiskEvaluator` interface separates risk evaluation from routing implementation.

This is a basic demonstration model, not a production fraud-detection system. Future improvements could include transaction history, velocity checks, suspicious activity indicators, and configurable risk rules.

### Routing Audit Logging and Traceability

The routing subsystem records the reasoning behind provider selection and payment processing.

The `RouteDecision` represents the outcome of a routing operation.

The decision and associated logs should capture:

- Transaction details.
- Evaluated routing rules.
- Matched routing rules.
- Rule evaluation priority.
- Transaction risk level.
- Provider eligibility.
- Provider availability.
- Selected primary provider.
- Processing result.
- Fallback eligibility.
- Fallback attempts.
- Whether fallback routing was used.
- Final payment outcome.
- Human-readable decision reason.

The `DecisionLogger` provides a central place to record routing decisions.

This creates a traceable record of why a provider was selected, why a fallback was attempted, and whether the transaction was successfully processed.

The audit trail is useful for debugging, demonstrating routing behaviour, and understanding unsuccessful transactions.

### Testing

JUnit 5 tests cover core functionality, including:

- Order total calculations.
- Quantity validation.
- Service-level order operations.
- Payment processing logic.
- Payment amount validation.
- Payment failure handling.
- Correct payment amounts passed to payment implementations.
- Transaction risk evaluation.
- Provider selection.
- Unsupported bank handling.
- Fallback routing.
- Provider availability.
- Case-insensitive bank matching.

Additional routing tests should verify:

- Actual provider payment execution.
- Primary provider processing failure.
- Fallback provider processing success.
- Both providers failing.
- Rule priority and evaluation order.
- Rule-based provider eligibility.
- Audit information for successful and unsuccessful processing.

**Previously verified baseline:** 17 tests passed, with zero failures or errors. This result predates the additional provider-execution and rule-driven routing changes and must be re-verified after implementation.

## Project Structure

```text
src/
├── main/
│   └── java/
│       ├── app/
│       │   └── PayNestApplication.java
│       ├── config/
│       │   └── RoutingConfig.java
│       ├── domain/
│       │   ├── Customer.java
│       │   ├── Order.java
│       │   ├── OrderItem.java
│       │   ├── Product.java
│       │   └── Transaction.java
│       ├── payment/
│       │   ├── CardPayment.java
│       │   ├── EftPayment.java
│       │   ├── PayJustNowPayment.java
│       │   ├── PaymentMethod.java
│       │   ├── PaymentProcessor.java
│       │   └── WalletPayment.java
│       ├── providers/
│       │   ├── BasePaymentProvider.java
│       │   ├── PaymentProvider.java
│       │   ├── ProviderA.java
│       │   └── ProviderB.java
│       ├── risk/
│       │   ├── BasicRiskEvaluator.java
│       │   ├── RiskEvaluator.java
│       │   └── RiskLevel.java
│       ├── routing/
│       │   ├── DecisionLogger.java
│       │   ├── DefaultRoutingEngine.java
│       │   ├── RouteDecision.java
│       │   └── RoutingEngine.java
│       ├── rules/
│       │   ├── AbstractRoutingRule.java
│       │   ├── AmountRoutingRule.java
│       │   ├── BankSupportRule.java
│       │   ├── FallbackRule.java
│       │   └── RoutingRule.java
│       └── service/
│           └── OrderService.java
└── test/
    └── java/
        ├── domain/
        │   └── OrderTest.java
        ├── payment/
        │   └── PaymentMethodTest.java
        ├── risk/
        │   └── BasicRiskEvaluatorTest.java
        ├── routing/
        │   └── DefaultRoutingEngineTest.java
        └── service/
            └── OrderServiceTest.java
```

## Tech Stack

- Java 21
- Maven
- JUnit 5
- `BigDecimal` for monetary calculations

## Prerequisites

- Java 21 or newer.
- Maven installed and available on your PATH.

## Getting Started

### 1. Clone the Repository

Clone the project repository and navigate into the project directory.

### 2. Compile the Project

```bash
mvn clean compile
```

### 3. Run All Tests

```bash
mvn clean test
```

### 4. Run the Demonstration Application

```bash
mvn exec:java
```

Alternatively:

```bash
mvn exec:java -Dexec.mainClass=app.PayNestApplication
```

## Expected Demonstrations

The application demonstrates order checkout and payment-provider routing.

### Order Checkout

The application creates an order containing:

- 1 Laptop at R12,000.
- 2 Mice at R200 each.
- 5 Headphones at R1,500 each.

The order total is R19,900.

After displaying the order summary, the application uses `CardPayment` to process the payment.

The payment object is assigned to a `PaymentMethod` interface reference, demonstrating polymorphism.

### Payment Routing

The routing demonstration evaluates sample transactions.

| Scenario | Amount | Bank | Expected result |
|---|---:|---|---|
| Low-value transaction | R500 | FNB | Provider A |
| High-value transaction | R15,000 | CAPITEC | Provider B |
| Unsupported bank | R500 | NEDBANK | Rejected |
| Fallback transaction | R500 | FNB | Provider B fallback |

For the fallback scenario, Provider A is temporarily marked unavailable. Provider B is selected if it supports FNB and is available.

The updated routing flow is intended to execute the transaction through the selected provider rather than stopping after provider selection.

If the primary provider cannot process the transaction, the routing engine evaluates and attempts an eligible fallback provider.

The final decision records whether processing succeeded, whether fallback was used, and why the routing outcome occurred.

## Example Checkout Output

```text
Order summary
========================
Customer: Wesley Henry
Email: wesleyhenry@umuzi.org
========================
Order ID: 1
Items:
 - Laptop | x1 | R12000,00
 - Mouse | x2 | R400,00
 - Headphones | x5 | R7500,00
========================
Total: R19900,00
========================
Processing Card Payment of R19900,00
Payment successful via CARD
Amount: R19900,00
=========================
Payment successful.
Order Completed!
Order ID: 1
Payment Method: CARD
Total Amount Paid: R19900,00
=========================
```

*Note: The example output assumes the payment succeeds and reflects the application's demonstrated checkout formatting.*

## Payment Design Diagram

The following class diagram illustrates the payment interface and its implementations.

```mermaid
classDiagram
    class PaymentMethod {
        <<interface>>
        +processPayment(BigDecimal amount) boolean
        +isValidAmount(BigDecimal amount) boolean
        +doProcess(BigDecimal amount) boolean
        +getPaymentType() String
    }

    class CardPayment {
        +doProcess(BigDecimal amount) boolean
        +getPaymentType() String
    }

    class EftPayment {
        +doProcess(BigDecimal amount) boolean
        +getPaymentType() String
    }

    class WalletPayment {
        +doProcess(BigDecimal amount) boolean
        +getPaymentType() String
    }

    class PayJustNowPayment {
        +doProcess(BigDecimal amount) boolean
        +getPaymentType() String
    }

    PaymentMethod <|.. CardPayment
    PaymentMethod <|.. EftPayment
    PaymentMethod <|.. WalletPayment
    PaymentMethod <|.. PayJustNowPayment
```

The diagram shows that all four payment classes implement the same `PaymentMethod` interface while providing their own payment-processing behaviour.

The shared default methods handle common validation and payment execution. Concrete classes implement the actual payment behaviour.

## Routing Architecture Diagram

The following class diagram illustrates the routing subsystem, including transaction risk evaluation, prioritised routing rules, provider selection, fallback processing, and audit logging.

```mermaid
classDiagram
    direction TB

    class Transaction {
        -BigDecimal amount
        -String bank
        -Instant timestamp
        +getAmountDecimal() BigDecimal
        +getBank() String
        +getTimestamp() Instant
    }

    class RoutingEngine {
        <<interface>>
        +route(Transaction) RouteDecision
    }

    class DefaultRoutingEngine {
        -List~RoutingRule~ rules
        -List~PaymentProvider~ providers
        -RoutingConfig config
        +route(Transaction) RouteDecision
    }

    class RoutingConfig {
        -BigDecimal lowAmountThreshold
        -Set~String~ providerABanks
        -Set~String~ providerBBanks
    }

    class RoutingRule {
        <<interface>>
        +matches(Transaction) boolean
        +priority() int
    }

    class AbstractRoutingRule {
        #int priority
    }

    class AmountRoutingRule
    class BankSupportRule
    class FallbackRule

    class RouteDecision {
        -PaymentProvider selectedProvider
        -String reason
        -List~String~ evaluatedRules
        -List~String~ appliedRules
        -boolean fallbackUsed
        -boolean processingSuccessful
        +getSelectedProvider() PaymentProvider
        +getReason() String
        +getAppliedRules() List~String~
        +isFallbackUsed() boolean
        +isProcessingSuccessful() boolean
    }

    class PaymentProvider {
        <<interface>>
        +process(Transaction) boolean
        +isAvailable() boolean
    }

    class BasePaymentProvider {
        -boolean available
        +isAvailable() boolean
        +setAvailable(boolean) void
    }

    class ProviderA {
        +process(Transaction) boolean
    }

    class ProviderB {
        +process(Transaction) boolean
    }

    class RiskEvaluator {
        <<interface>>
        +evaluate(Transaction) RiskLevel
    }

    class BasicRiskEvaluator {
        +evaluate(Transaction) RiskLevel
    }

    class RiskLevel {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
    }

    class DecisionLogger {
        +log(RouteDecision) void
    }

    RoutingEngine <|.. DefaultRoutingEngine

    RoutingRule <|.. AbstractRoutingRule
    AbstractRoutingRule <|-- AmountRoutingRule
    AbstractRoutingRule <|-- BankSupportRule
    AbstractRoutingRule <|-- FallbackRule

    PaymentProvider <|.. BasePaymentProvider
    BasePaymentProvider <|-- ProviderA
    BasePaymentProvider <|-- ProviderB

    RiskEvaluator <|.. BasicRiskEvaluator
    BasicRiskEvaluator --> RiskLevel

    DefaultRoutingEngine --> RoutingConfig
    DefaultRoutingEngine --> RoutingRule
    DefaultRoutingEngine --> PaymentProvider
    DefaultRoutingEngine --> RouteDecision
    DefaultRoutingEngine --> RiskEvaluator

    RoutingEngine ..> Transaction
    RouteDecision --> PaymentProvider
    DecisionLogger ..> RouteDecision
    RiskEvaluator ..> Transaction
```

### Routing Design Responsibilities

- **Transaction:** Represents the transaction amount, bank identifier, and timestamp.
- **RoutingEngine:** Defines the contract for evaluating and routing transactions.
- **DefaultRoutingEngine:** Coordinates rule evaluation, provider eligibility, payment execution, and fallback processing.
- **RoutingConfig:** Stores configurable routing thresholds and supported bank sets.
- **RoutingRule:** Defines a routing condition and its evaluation priority.
- **AmountRoutingRule:** Evaluates transaction amounts against configured thresholds.
- **BankSupportRule:** Determines whether a provider supports a transaction's bank.
- **FallbackRule:** Evaluates whether an alternative provider is eligible for fallback processing.
- **RouteDecision:** Encapsulates the selected provider, decision explanation, evaluated rules, applied rules, fallback status, and processing outcome.
- **PaymentProvider:** Defines the contract for provider processing and availability.
- **BasePaymentProvider:** Provides shared provider availability behaviour.
- **ProviderA and ProviderB:** Simulate separate payment-processing providers.
- **RiskEvaluator:** Evaluates transaction risk before routing.
- **DecisionLogger:** Records routing outcomes for auditability.

The architecture separates routing policy from provider implementations, allowing additional providers and routing rules to be introduced without redesigning the entire application.

## Polymorphism Demonstration

Polymorphism is demonstrated in the `PayNestApplication` class through:

```java
PaymentMethod paymentMethod = new CardPayment();
```

Here:

- `PaymentMethod` is the interface reference.
- `CardPayment` is the concrete implementation.

The checkout process is then called using:

```java
order.checkout(paymentMethod);
```

The `Order` class works with the `PaymentMethod` abstraction instead of depending directly on `CardPayment`.

This allows different payment implementations, such as `EftPayment`, `WalletPayment`, and `PayJustNowPayment`, to be passed to the same checkout method.

Java determines which concrete implementation executes at runtime based on the actual payment object.

This demonstrates **runtime polymorphism**, where different objects are accessed through a common abstraction while providing their own behaviour.

## Design Notes

### Why OrderItem Exists

`OrderItem` separates the order into individual line entries so each product can track its own quantity and subtotal independently. This keeps the order model cleaner and easier to extend.

### Why Order Owns Its Items

The `Order` class manages the collection of items so totals remain consistent and validation occurs in one place. This provides a foundation for features such as discounts, VAT calculations, and stock management.

### Payment Abstraction and Polymorphism

The `PaymentMethod` interface provides a common contract for all payment implementations.

Shared validation and processing behaviour is handled through interface default methods, while concrete payment classes provide their own processing behaviour.

This allows the `Order` class to use the same checkout process regardless of the selected payment method.

### Separation of Payment Methods and Providers

A payment method represents how a customer intends to pay, such as by card or wallet.

A payment provider represents the processor selected to handle a transaction.

Keeping these concepts separate makes the application easier to extend and maintain.

### Rule-Based Routing

The routing subsystem separates routing behaviour into individual rules and a routing engine.

`RoutingConfig` holds configurable routing thresholds and provider bank support.

`DefaultRoutingEngine` evaluates rules in priority order, determines provider eligibility, and executes payment processing through the selected provider.

If processing fails, the engine evaluates fallback eligibility and can attempt an alternative provider.

### Routing Traceability

The routing decision records the rules evaluated, rules matched, provider selection, fallback attempts, and final processing outcome.

This makes it easier to understand why a transaction was accepted, rejected, or redirected to another provider.

### Risk Evaluation

The risk evaluator is separated from provider routing so transaction risk can be assessed before provider selection.

The current amount-based model provides a foundation for more advanced risk evaluation.

### Monetary Precision

`BigDecimal` is used for monetary values and calculations to avoid the precision problems associated with floating-point types such as `double`.

### Extensibility

The design keeps domain models, payment methods, providers, routing, rules, risk evaluation, and services in separate packages.

This makes it easier to introduce new payment methods, providers, routing rules, and risk checks without placing all business logic in one class.

## Future Improvements

Potential extensions include:

- Additional payment providers.
- More configurable routing strategies.
- Persistent transaction and routing audit history.
- More advanced risk evaluation.
- Provider-specific retry policies.
- Configurable provider timeouts.
- Integration with real payment gateways.
- Improved reporting and transaction monitoring.

## Author

Wesley Henry

IMI Java Trainee