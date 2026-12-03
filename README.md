# PayNest Commerce Kernel

PayNest is a Java-based commerce and payment demonstration application designed for small South African merchants.

The project combines lightweight order management with a configurable payment-routing subsystem. It demonstrates object-oriented programming, payment abstraction, rule-based routing, transaction risk evaluation, and audit logging.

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
- Apply fallback routing when a primary provider is unavailable.
- Record routing decisions for audit purposes.

The implementation focuses on maintainability and extensibility while keeping the business logic simple and readable.

## Features

### Product Management

- Store product ID, name, and price.
- Calculate product totals based on quantity.
- Keep pricing logic separate from order logic.

### Customer Management

- Create customer accounts with ID, name, and email.
- Associate customers with orders.

### Order Management

- Create orders for customers.
- Add products to orders with quantities.
- Calculate total costs automatically.
- Print formatted summaries for checkout.
- Validate that quantity values are greater than zero.

### Payment Handling

The project uses a `PaymentMethod` abstraction to provide a common structure for different payment implementations.

Supported payment methods include:

- `CardPayment`
- `EftPayment`
- `WalletPayment`
- `PayJustNowPayment`

The common payment abstraction handles shared validation and processing behaviour, while concrete payment implementations provide their own payment-processing behaviour.

This makes it easier to introduce additional payment options without changing the existing checkout logic.

### Payment Provider Routing

The routing subsystem demonstrates how transactions can be directed to different payment providers based on configurable routing criteria.

Supported providers:

- `ProviderA`
- `ProviderB`

Routing decisions consider:

- Transaction amount.
- Supported bank identifiers.
- Provider availability.
- Fallback eligibility.

The default low-amount threshold is R1,000.00.

| Condition | Routing behaviour |
|---|---|
| Amount at or below R1,000 | Prefer Provider A |
| Amount above R1,000 | Prefer Provider B |
| Bank unsupported by both providers | Reject routing |
| Primary provider unavailable | Attempt eligible fallback |
| No eligible provider available | Return no selected provider |

Unsupported banks are rejected rather than silently routed to an unrelated provider.

### Transaction Risk Evaluation

The risk subsystem evaluates transactions before provider selection.

The current `BasicRiskEvaluator` uses transaction amount to assign a risk level.

| Transaction amount | Risk level |
|---|---|
| Up to R1,000 | LOW |
| Above R1,000 up to R10,000 | MEDIUM |
| Above R10,000 | HIGH |

Transactions must have an amount greater than zero.

This is a basic demonstration model, not a production fraud-detection system. Future improvements could include transaction history, velocity checks, suspicious activity indicators, and configurable risk rules.

### Routing Audit Logging

The `DecisionLogger` records routing decisions, including:

- Selected provider.
- Human-readable decision reason.
- Applied routing rules.
- Whether fallback routing was used.

This provides a simple audit trail for understanding why a transaction was routed or rejected.

### Testing

JUnit 5 tests cover core functionality, including:

- Order total calculations.
- Quantity validation.
- Service-level order operations.
- Payment processing logic.
- Payment failure handling.
- Correct payment amounts passed to payment implementations.
- Transaction risk evaluation.
- Provider selection.
- Unsupported bank handling.
- Fallback routing.
- Provider availability.
- Case-insensitive bank matching.

Latest verified result: **17 tests passed, with zero failures or errors.**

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

The application runs two demonstrations.

### Order Checkout

The application creates an order containing:

- 1 Laptop at R12,000.
- 2 Mice at R200 each.
- 5 Headphones at R1,500 each.

The order total is R19,900.

After displaying the order summary, the application uses `CardPayment` to process the payment.

The payment object is assigned to a `PaymentMethod` interface reference, demonstrating polymorphism.

### Payment Routing

The routing demonstration evaluates four sample transactions.

| Scenario | Amount | Bank | Expected result |
|---|---:|---|---|
| Low-value transaction | R500 | FNB | Provider A |
| High-value transaction | R15,000 | CAPITEC | Provider B |
| Unsupported bank | R500 | NEDBANK | Rejected |
| Fallback transaction | R500 | FNB | Provider B fallback |

For the fallback scenario, Provider A is temporarily marked unavailable. Provider B is selected because it supports FNB and remains available.

The demonstration evaluates risk before selecting a provider and logs the routing decision.

**Note:** The routing demonstration selects a provider but does not execute a second payment. Provider selection and payment processing are separate operations.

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

*Note: The example output assumes the payment succeeds and reflects the application's current formatting.*

## Payment Design Diagram

The following class diagram illustrates the payment abstraction and its implementations.

```mermaid
classDiagram
    class PaymentMethod {
        <<interface>>
        +processPayment(double amount) boolean
        +isValidAmount(double amount) boolean
        +doProcess(double amount) boolean
        +getPaymentType() String
    }

    class CardPayment {
        +doProcess(double amount) boolean
        +getPaymentType() String
    }

    class EftPayment {
        +doProcess(double amount) boolean
        +getPaymentType() String
    }

    class WalletPayment {
        +doProcess(double amount) boolean
        +getPaymentType() String
    }

    class PayJustNowPayment {
        +doProcess(double amount) boolean
        +getPaymentType() String
    }

    PaymentMethod <|.. CardPayment
    PaymentMethod <|.. EftPayment
    PaymentMethod <|.. WalletPayment
    PaymentMethod <|.. PayJustNowPayment
```

The diagram shows that all four payment classes implement the same `PaymentMethod` interface while providing their own payment-processing behaviour.

## Routing Architecture Diagram

The following class diagram illustrates the payment-routing subsystem, including transaction risk evaluation, routing rules, provider selection, and audit logging.

```mermaid
classDiagram
    direction TB

    class Transaction {
        -double amount
        -String bank
        -Instant timestamp
        +getAmount() double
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
        -List~String~ appliedRules
        -boolean fallbackUsed
        +getSelectedProvider() PaymentProvider
        +getReason() String
        +getAppliedRules() List~String~
        +isFallbackUsed() boolean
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

    RoutingEngine ..> Transaction
    RouteDecision --> PaymentProvider
    DecisionLogger ..> RouteDecision
    RiskEvaluator ..> Transaction
```

### Routing Design Responsibilities

- **Transaction:** Represents the transaction amount, bank identifier, and timestamp.
- **RoutingEngine:** Defines the contract for evaluating a transaction and producing a routing decision.
- **DefaultRoutingEngine:** Evaluates configured rules, bank support, and provider availability to select an eligible provider.
- **RoutingConfig:** Stores the low-amount threshold and supported bank sets for providers.
- **RoutingRule:** Defines a routing condition and its evaluation priority.
- **AmountRoutingRule:** Identifies low-value transactions based on the configured threshold.
- **BankSupportRule:** Determines whether a transaction's bank is supported.
- **FallbackRule:** Identifies bank support eligibility for fallback routing.
- **RouteDecision:** Encapsulates the selected provider, decision explanation, applied rules, and fallback status.
- **PaymentProvider:** Defines the contract for provider processing and availability.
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

The `PaymentMethod` abstraction provides a common structure for all payment implementations.

Shared validation and processing behaviour is handled through the common payment abstraction, while concrete payment classes provide their own processing behaviour.

This allows the `Order` class to use the same checkout process regardless of the selected payment method.

### Separation of Payment Methods and Providers

A payment method represents how a customer intends to pay, such as by card or wallet.

A payment provider represents the external processor selected to handle a transaction.

Keeping these concepts separate makes the application easier to extend and maintain.

### Rule-Based Routing

The routing subsystem separates routing behaviour into individual rules and a routing engine.

`RoutingConfig` holds configurable routing thresholds and provider bank support.

`DefaultRoutingEngine` evaluates routing rules in priority order and selects an eligible provider based on transaction amount, bank support, and provider availability.

`RouteDecision` stores the outcome, reason, applied rules, and fallback status.

### Risk Evaluation

The risk evaluator is separated from provider routing so transaction risk can be assessed before provider selection.

The current amount-based model provides a foundation for more advanced risk evaluation.

### Extensibility

The design keeps domain models, payment methods, providers, routing, rules, risk evaluation, and services in separate packages.

This makes it easier to introduce new payment methods, providers, routing rules, and risk checks without placing all business logic in one class.

## Author

Wesley Henry

IMI Java Trainee
