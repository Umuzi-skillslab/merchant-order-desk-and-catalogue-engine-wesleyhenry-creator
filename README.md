# PayNest Commerce Kernel

PayNest is a Java-based commerce and payment demonstration application designed for small South African merchants.

The project combines lightweight order management with a configurable payment-routing subsystem. It demonstrates object-oriented programming, abstract-class-based payment abstraction, runtime polymorphism, transaction risk evaluation, rule-driven routing, and provider selection.

The application is developed using Java 21, Maven, and JUnit 5.

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Project Architecture](#project-architecture)
- [Payment Design](#payment-design)
- [Payment Provider Routing](#payment-provider-routing)
- [Transaction Risk Evaluation](#transaction-risk-evaluation)
- [Implemented Functionality](#implemented-functionality)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Example Application Output](#example-application-output)
- [Design Decisions](#design-decisions)
- [Future Improvements](#future-improvements)
- [Conclusion](#conclusion)
- [Author](#author)

## Overview

PayNest demonstrates how a merchant application can manage products, customers, orders, payments, and payment provider routing.

The application allows a merchant to:

- Create and manage products.
- Create and store customer details.
- Build orders for customers.
- Add products with quantities to orders.
- Calculate line totals and grand totals.
- Print formatted order summaries.
- Process payments using different payment methods.
- Evaluate transaction risk.
- Route transactions between payment providers.
- Check provider availability.
- Attempt fallback provider selection when the primary provider is unavailable.
- Record routing decisions and their explanations.

The implementation focuses on maintainability and extensibility while keeping the business logic simple and readable.

## Features

### Product Management

- Store product information, including product ID, name, and price.
- Calculate product totals based on quantity.
- Keep product pricing logic separate from order logic.
- Use `BigDecimal` for monetary calculations to avoid floating-point precision issues.

### Customer Management

- Create customer accounts with identifying information such as ID, name, and email.
- Associate customers with orders.
- Display customer information in order summaries.

### Order Management

- Create orders for customers.
- Add products to orders with quantities.
- Calculate total costs automatically.
- Print formatted order summaries.
- Validate quantity values.
- Use decimal-based calculations for order totals.

### Payment Handling

The project uses an abstract `PaymentMethod` class to provide a shared payment workflow for different payment implementations.

Supported payment methods include:

- `CardPayment`
- `EftPayment`
- `WalletPayment`
- `PayJustNowPayment`

The payment abstraction provides shared payment validation and a consistent payment-processing contract.

Each concrete payment class provides its own payment-specific behaviour.

This design demonstrates inheritance and runtime polymorphism. The checkout process works with the `PaymentMethod` abstraction rather than depending directly on individual payment implementations.

### Payment Provider Routing

The routing subsystem selects a payment provider based on transaction information and configured routing rules.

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

The default low-amount threshold is R1,000.00.

| Condition | Routing behaviour |
|---|---|
| Amount at or below R1,000 | Prefer Provider A |
| Amount above R1,000 | Prefer Provider B |
| Bank unsupported by both providers | Reject routing |
| Primary provider unavailable | Attempt an eligible fallback |
| No eligible provider available | Return a routing decision without a selected provider |

**Implementation boundary:** The current routing engine selects a provider and returns a `RouteDecision`. It does not execute payment processing through the selected provider. Provider processing and processing-failure fallback are future improvements.

### Rule-Driven Routing

The routing subsystem separates routing policy from the routing engine.

The `RoutingRule` interface defines the common rule contract, including transaction matching and evaluation priority.

The routing subsystem includes:

| Rule | Responsibility |
|---|---|
| `AmountRoutingRule` | Evaluates transaction amount conditions |
| `BankSupportRule` | Checks supported bank conditions |
| `FallbackRule` | Supports fallback eligibility decisions |

Rules are evaluated in priority order.

The `RoutingConfig` class stores configurable routing settings, including:

- Low-amount threshold.
- Provider A supported banks.
- Provider B supported banks.
- Risk evaluation thresholds.

This keeps routing configuration separate from the routing engine.

### Transaction Risk Evaluation

The risk subsystem evaluates transactions using `BasicRiskEvaluator`.

The current amount-based model assigns a risk level using configured thresholds.

| Transaction amount | Risk level |
|---|---|
| Up to R1,000 | LOW |
| Above R1,000 up to R10,000 | MEDIUM |
| Above R10,000 | HIGH |

Risk levels:

- `LOW`
- `MEDIUM`
- `HIGH`

The `RiskEvaluator` abstraction separates risk evaluation from other application responsibilities.

**Current limitation:** Risk evaluation is demonstrated separately in the application. It is not currently injected into or used by `DefaultRoutingEngine` to influence provider selection.

This is a basic demonstration model, not a production fraud-detection system.

### Routing Decisions and Traceability

The `RouteDecision` represents the outcome of a routing operation.

It records:

- The selected provider, if one is eligible.
- A human-readable decision reason.
- The applied routing rules.
- Whether fallback selection was used.

The `DecisionLogger` provides a central place to display routing decisions.

The current implementation does not persist routing history or record an actual provider-processing outcome.

### Testing

JUnit 5 tests cover core application functionality, including:

- Order total calculations.
- Order operations.
- Payment processing logic.
- Payment amount validation.
- Payment success and failure scenarios.
- Transaction risk evaluation.
- Provider selection.
- Unsupported bank handling.
- Fallback routing.
- Provider availability.
- Routing decisions.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Application development |
| Maven | Build and dependency management |
| JUnit 5 | Unit testing |
| `BigDecimal` | Monetary calculations |
| Git | Version control |

## Project Architecture

The application separates responsibilities into domain, payment, service, risk, routing, rules, providers, configuration, and application packages.

The main components include:

- `domain` — customer, product, order, order item, and transaction models.
- `payment` — the abstract payment class, payment processor, and concrete payment subclasses.
- `service` — order processing and checkout services.
- `risk` — transaction risk evaluation.
- `routing` — routing engine, routing decisions, and decision logging.
- `rules` — routing rule definitions and implementations.
- `providers` — payment provider abstractions and implementations.
- `config` — routing configuration.
- `app` — application entry point and demonstrations.

## Payment Design

The payment component uses the abstract `PaymentMethod` class to define a shared payment workflow for different payment methods.

Concrete payment classes extend this abstract class and provide their payment-specific execution behaviour, allowing checkout to work with different payment methods through a shared abstraction.

### Payment Design Class Diagram

```mermaid
classDiagram
    class PaymentMethod {
        <<abstract>>
        +processPayment(amount: BigDecimal) boolean
        +processPayment(amount: double) boolean
        #isValidAmount(amount: BigDecimal) boolean
        #doProcess(amount: BigDecimal) boolean
        +getPaymentType() String
    }

    PaymentMethod <|-- CardPayment
    PaymentMethod <|-- EftPayment
    PaymentMethod <|-- WalletPayment
    PaymentMethod <|-- PayJustNowPayment
```

*The diagram illustrates the abstract payment class and its concrete subclasses.*

### Payment Design Principles

**Abstraction**

`PaymentMethod` defines the common payment contract.

**Polymorphism**

Different payment implementations can be handled through a shared `PaymentMethod` reference.

**Encapsulation**

Each payment implementation manages its own payment-specific behaviour.

**Validation**

Shared payment amount validation is implemented in the abstract class through `isValidAmount(BigDecimal)`, which can be reused or overridden by subclasses.

### Polymorphism Demonstration

Polymorphism is demonstrated in `PayNestApplication` through:

```java
PaymentMethod paymentMethod = new CardPayment();
```

Here:

- `PaymentMethod` is the abstract-class reference type.
- `CardPayment` is the concrete subclass.

The checkout process uses the payment abstraction:

```java
order.checkout(paymentMethod);
```

The `Order` class works with the `PaymentMethod` abstraction instead of depending directly on `CardPayment`.

This allows different payment implementations, such as `EftPayment`, `WalletPayment`, and `PayJustNowPayment`, to be passed to the same checkout method.

Java determines which concrete implementation executes at runtime based on the actual payment object.

This demonstrates **runtime polymorphism**.

## Payment Provider Routing

The routing subsystem is responsible for selecting an eligible payment provider based on transaction information, configured bank support, provider availability, and routing rules.

### Routing Configuration

The current application configures supported banks as follows:

| Provider | Supported banks |
|---|---|
| Provider A | FNB, ABSA |
| Provider B | FNB, CAPITEC |

The default low-amount threshold is R1,000.00.

The `RoutingConfig` class uses defensive-copy getters for its bank collections. Consequently, supported banks must be configured through the corresponding setter methods.

### Routing Architecture Diagram

```mermaid
classDiagram
    direction TB

    class Transaction {
        -BigDecimal amount
        -String bank
        -Instant timestamp
        +getAmount() BigDecimal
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
        -BigDecimal lowRiskLimit
        -BigDecimal mediumRiskLimit
        -Set~String~ providerABanks
        -Set~String~ providerBBanks
    }

    class RoutingRule {
        <<interface>>
        +matches(Transaction) boolean
        +getPriority() int
    }

    class AbstractRoutingRule {
        <<abstract>>
    }

    class AmountRoutingRule
    class BankSupportRule
    class FallbackRule

    class RouteDecision {
        -PaymentProvider selectedProvider
        -String reason
        -List~String~ appliedRules
        -boolean fallbackUsed
    }

    class PaymentProvider {
        <<interface>>
        +process(Transaction) boolean
        +isAvailable() boolean
    }

    class ProviderA
    class ProviderB

    class BasicRiskEvaluator

    class RoutingPlan {
        -Class~PaymentProvider~ primaryProvider
        -Class~PaymentProvider~ fallbackProvider
        -String description
    }

    RoutingEngine <|.. DefaultRoutingEngine

    RoutingRule <|.. AbstractRoutingRule
    AbstractRoutingRule <|-- AmountRoutingRule
    AbstractRoutingRule <|-- BankSupportRule
    AbstractRoutingRule <|-- FallbackRule

    PaymentProvider <|.. ProviderA
    PaymentProvider <|.. ProviderB

    DefaultRoutingEngine --> RoutingConfig
    DefaultRoutingEngine --> RoutingRule
    DefaultRoutingEngine --> PaymentProvider
    DefaultRoutingEngine --> RouteDecision

    RoutingRule --> Transaction
    RoutingEngine --> Transaction

    BasicRiskEvaluator --> RoutingConfig
```

*The diagram shows the routing architecture. `BasicRiskEvaluator` is demonstrated separately and is not currently injected into the routing engine. `RoutingPlan` is a data holder and does not currently control provider selection.*

### Routing Design Responsibilities

| Component | Responsibility |
|---|---|
| `Transaction` | Represents transaction amount, bank, and timestamp |
| `RoutingEngine` | Defines the routing contract |
| `DefaultRoutingEngine` | Coordinates rule evaluation and provider selection |
| `RoutingConfig` | Stores routing thresholds and supported bank sets |
| `RoutingRule` | Defines a routing condition and evaluation priority |
| `AmountRoutingRule` | Evaluates transaction amount conditions |
| `BankSupportRule` | Checks whether a bank is supported |
| `FallbackRule` | Supports fallback eligibility decisions |
| `RouteDecision` | Records selected provider, reason, applied rules, and fallback status |
| `PaymentProvider` | Defines the provider processing and availability contract |
| `ProviderA` / `ProviderB` | Provide concrete provider implementations |
| `BasicRiskEvaluator` | Evaluates transaction risk separately |
| `RoutingPlan` | Holds primary and fallback provider class references |
| `DecisionLogger` | Displays routing decisions |

### Provider Selection Flow

The current routing process follows this sequence:

1. Receive a transaction.
2. Validate the transaction reference.
3. Normalize the bank identifier.
4. Evaluate configured routing rules.
5. Determine whether the bank is supported.
6. Reject routing if neither provider supports the bank.
7. Determine the preferred provider based on transaction amount.
8. Check provider availability.
9. Select the primary provider if eligible.
10. Attempt fallback selection if the primary provider is unavailable and an eligible alternative exists.
11. Return a `RouteDecision` describing the result.

**Important:** This flow ends with provider selection. The selected provider's `process(Transaction)` method is not currently called by `DefaultRoutingEngine`.

A successful routing decision therefore indicates provider selection, not successful payment execution.

## Implemented Functionality

This section describes functionality currently implemented and verified in the application.

### 1. Order Checkout

The application demonstrates an order containing:

| Product | Quantity | Unit price | Subtotal |
|---|---:|---:|---:|
| Laptop | 1 | R12,000.00 | R12,000.00 |
| Mouse | 2 | R200.00 | R400.00 |
| Headphones | 5 | R1,500.00 | R7,500.00 |
| **Total** | | | **R19,900.00** |

The checkout demonstration uses `CardPayment` to process the order payment.

### 2. Payment Methods

The payment component supports multiple concrete subclasses of the abstract `PaymentMethod` class.

The tests cover payment validation, successful payment scenarios, and unsuccessful payment scenarios.

### 3. Risk Evaluation

The application demonstrates risk evaluation separately from provider selection.

Transactions are classified into LOW, MEDIUM, or HIGH risk levels using the configured risk evaluator.

### 4. Provider Routing

The routing demonstration covers four scenarios:

| Scenario | Transaction | Routing result |
|---|---|---|
| Low-value transaction | R500.00, FNB | Provider A |
| High-value transaction | R15,000.00, CAPITEC | Provider B |
| Unsupported bank | R500.00, NEDBANK | Routing rejected |
| Fallback transaction | R500.00, FNB, Provider A unavailable | Provider B |

The routing engine records the selected provider, reason, applied rules, and whether fallback was used.

### 5. Routing Limitations

The following capabilities are not yet implemented in the routing engine:

- Calling the selected provider's `process()` method.
- Detecting an actual provider payment-processing failure.
- Attempting fallback after a failed payment-processing attempt.
- Integrating risk evaluation directly into routing decisions.
- Persisting routing decisions as an audit history.
- Using `RoutingPlan` to drive provider selection.

These are identified as future improvements rather than completed features.

## Project Structure

The project is organized into separate packages for the main application responsibilities.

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
│       │   ├── RoutingPlan.java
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

The application contains 31 main Java source files and 5 test classes.
```

## Getting Started

### Prerequisites

- Java Development Kit (JDK) 21 or newer.
- Apache Maven installed and available on your PATH.
- Git.

### 1. Clone the Repository

```bash
git clone <repository-url>
cd merchant-order-desk-and-catalogue-engine-wesleyhenry-creator
```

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
java -cp target/classes app.PayNestApplication
```

The application runs the order checkout demonstration followed by the payment provider routing demonstration.

## Example Application Output

The following examples reflect the verified application behaviour.

### Order Checkout

```text
========== ORDER CHECKOUT ==========

Order summary
========================
Customer: Wesley Henry
Email: wesleyhenry@umuzi.org
========================
Order ID: 1
Items:
 - Laptop | x1 | R12000.00
 - Mouse | x2 | R400.00
 - Headphones | x5 | R7500.00
========================
Total: R19900.00
=========================
Processing Card Payment of R19900.00
Payment successful via CARD
Amount: R19900.00
=========================
Payment successful.
Order Completed!
Order ID: 1
Payment Method: CARD
Total Amount Paid: R19900.00
=========================
```

### Payment Provider Routing

```text
========== PAYMENT ROUTING DEMO ==========

--- LOW-VALUE TRANSACTION ---
Transaction amount: R500.0
Bank: FNB
Risk level: LOW
[RouteDecision] provider=ProviderA reason="Provider A selected because transaction amount R500.0 is at or below 1000.00 and the bank is supported." appliedRules=[AmountRoutingRule, BankSupportRule, PrimaryProviderSelection] fallback=false

--- HIGH-VALUE TRANSACTION ---
Transaction amount: R15000.0
Bank: CAPITEC
Risk level: HIGH
[RouteDecision] provider=ProviderB reason="Provider B selected because transaction amount R15000.0 is above 1000.00 and the bank is supported." appliedRules=[BankSupportRule, PrimaryProviderSelection] fallback=false

--- UNSUPPORTED BANK ---
Transaction amount: R500.0
Bank: NEDBANK
Risk level: LOW
[RouteDecision] provider=NONE reason="Bank NEDBANK is not supported by Provider A or Provider B. Routing rejected; fallback not permitted." appliedRules=[AmountRoutingRule] fallback=false

--- FALLBACK TRANSACTION ---
Transaction amount: R500.0
Bank: FNB
Risk level: LOW
[RouteDecision] provider=ProviderB reason="Provider A is currently unavailable. Fallback engaged: Provider B supports bank FNB and is available." appliedRules=[AmountRoutingRule, BankSupportRule, FallbackRule] fallback=true

========== ROUTING DEMO COMPLETE ==========
```

## Running Tests

Run the complete test suite using:

```bash
mvn clean test
```

### Verified Test Results

The latest verified test execution completed successfully on 4 December 2026.

| Test class | Tests | Result |
|---|---:|---|
| `OrderTest` | 1 | Passed |
| `PaymentMethodTest` | 6 | Passed |
| `BasicRiskEvaluatorTest` | 3 | Passed |
| `DefaultRoutingEngineTest` | 6 | Passed |
| `OrderServiceTest` | 1 | Passed |
| **Total** | **17** | **Passed** |

```text
Tests run: 17, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS
```

## Design Decisions

### Separation of Responsibilities

Order management, payment processing, risk evaluation, and provider routing are separate concerns.

This separation makes the application easier to understand, test, and extend.

### Why OrderItem Exists

`OrderItem` separates an order into individual line entries so each product can track its own quantity and subtotal independently.

This keeps the order model cleaner and easier to extend.

### Why Order Owns Its Items

The `Order` class manages its collection of items so totals remain consistent and validation occurs in one place.

This provides a foundation for future features such as discounts, VAT calculations, and stock management.

### Payment Abstraction and Polymorphism

The abstract `PaymentMethod` class provides a shared workflow for all payment implementations.

Shared amount validation is provided by the abstract class, while concrete payment subclasses implement their payment-specific behaviour through `doProcess(BigDecimal)`.

This allows the `Order` class to use the same checkout process regardless of the selected payment method.

### Separation of Payment Methods and Providers

A payment method represents how a customer intends to pay, such as by card or wallet.

A payment provider represents the processor selected by the routing subsystem.

Keeping these concepts separate makes the application easier to extend and maintain.

### Rule-Based Routing

The routing subsystem separates routing behaviour into individual rules and a routing engine.

`RoutingConfig` holds configurable routing thresholds and provider bank support.

`DefaultRoutingEngine` evaluates rules in priority order, determines provider eligibility, and returns a routing decision.

### Routing Traceability

The routing decision records the selected provider, applied rules, fallback status, and final decision explanation.

This makes it easier to understand why a transaction was accepted, rejected, or directed to an alternative provider.

### Risk Evaluation

The risk evaluator is separated from provider routing so transaction risk can be assessed independently.

The current amount-based model provides a foundation for more advanced risk evaluation.

### Monetary Precision

`BigDecimal` is used for monetary values and calculations to avoid the precision problems associated with floating-point types such as `double`.

### Extensibility

The design keeps domain models, payment methods, providers, routing, rules, risk evaluation, and services in separate packages.

This makes it easier to introduce new payment methods, providers, routing rules, and risk checks without placing all business logic in one class.

## Future Improvements

The following items are planned improvements and should not be interpreted as completed functionality.

- Integrate risk evaluation directly into provider routing decisions.
- Execute payment processing through the provider selected by the routing engine.
- Handle provider processing failures and trigger fallback after an actual payment attempt fails.
- Make `RoutingPlan` an active part of provider selection.
- Expand routing rules and support additional providers and banks.
- Introduce persistent transaction and routing decision storage.
- Add structured logging and persistent audit history.
- Add integration tests for complete checkout-to-provider execution.
- Introduce external configuration for provider availability and routing thresholds.
- Add provider-specific retry policies and configurable timeouts.
- Integrate with real payment gateways.
- Improve reporting and transaction monitoring.
- Extend risk evaluation with transaction history, velocity checks, and suspicious activity indicators.

## Conclusion

PayNest Commerce Kernel demonstrates a modular Java commerce application with order checkout, abstract-class-based payment processing, transaction risk evaluation, and configurable payment provider selection.

The current implementation provides a tested foundation for extending the application into a more complete payment orchestration system.

The distinction between implemented functionality and future improvements is intentional: the README documents what the application currently does while identifying the next steps toward a more integrated system.

## Author

**Wesley Henry**
IMI Java Trainee