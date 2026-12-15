# PayNest Commerce Kernel

PayNest is a Java-based commerce and payment demonstration application designed for small South African merchants.

The project combines lightweight order management with a configurable payment-routing subsystem. It demonstrates object-oriented programming, abstract-class-based payment abstraction, inheritance, runtime polymorphism, transaction risk evaluation, rule-driven routing, routing plans, and provider selection.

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
- [Running Tests](#running-tests)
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
- Check provider availability and eligibility.
- Attempt fallback provider selection when the primary provider is unavailable or ineligible.
- Record routing decisions and their explanations.
- Trace the results of routing-rule evaluations.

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

Each concrete payment class provides its own payment-specific behaviour through the shared abstraction.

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
- Routing-plan provider selection.
- Provider eligibility.
- Fallback eligibility.

The default low-amount threshold is R1,000.00.

| Condition | Routing behaviour |
|---|---|
| Amount at or below R1,000.00 | Prefer Provider A |
| Amount above R1,000.00 | Prefer Provider B |
| Bank unsupported by both providers | Reject routing |
| Primary provider unavailable or ineligible | Evaluate fallback |
| No eligible provider available | Return a decision without a selected provider |

**Implementation boundary:** The current routing engine selects a provider and returns a `RouteDecision`. It does not execute payment processing through the selected provider. Provider processing and fallback after an actual payment-processing failure are future improvements.

### Rule-Driven Routing

The routing subsystem separates routing policy from the routing engine.

The `RoutingRule` interface defines the common rule contract:

- `matches(Transaction)` determines whether a rule matches a transaction.
- `priority()` supplies the rule's execution priority.
- `routingPlan(Transaction)` optionally supplies a routing plan.

`AbstractRoutingRule` provides the shared priority implementation for concrete routing rules.

The current routing rules are:

| Rule | Responsibility |
|---|---|
| `AmountRoutingRule` | Matches transactions and produces an amount-based routing plan |
| `BankSupportRule` | Validates whether the transaction's bank is supported by configured providers |
| `FallbackRule` | Determines whether fallback routing is permitted |

#### Rule Execution Order

Rules are sorted by priority in ascending numerical order.

**Lower priority numbers execute first.** For example, a rule with priority `1` executes before a rule with priority `2`.

The `DefaultRoutingEngine` sorts the supplied rules using the `priority()` method. Execution order is therefore determined by priority rather than the original order in which rules were supplied to the engine.

The current configuration uses:

| Rule | Priority | Execution behaviour |
|---|---:|---|
| `AmountRoutingRule` | 1 | Evaluated during normal routing |
| `BankSupportRule` | 2 | Evaluated during normal routing |
| `FallbackRule` | 3 | Evaluated conditionally when fallback is required |

`FallbackRule` is intentionally evaluated separately. Although it has a priority value, it is skipped during normal rule iteration and considered only when the primary provider is unavailable or ineligible.

#### How AmountRoutingRule Produces a RoutingPlan

`AmountRoutingRule` is responsible for producing the amount-based routing strategy.

Its `matches()` method returns `true` for every non-null transaction. The amount comparison is performed separately by its `routingPlan()` method.

The `routingPlan()` method compares the transaction amount against the configured low-amount threshold.

The current behaviour is:

| Transaction amount | Primary provider | Fallback provider |
|---|---|---|
| R1,000.00 or below | Provider A | Provider B |
| Above R1,000.00 | Provider B | Provider A |

The rule creates a `RoutingPlan` containing:

- The primary provider class.
- The fallback provider class.
- A human-readable description of the routing strategy.

For example, a transaction of R500.00 produces a plan that prefers Provider A and identifies Provider B as the fallback.

A transaction of R15,000.00 produces a plan that prefers Provider B and identifies Provider A as the fallback.

The `DefaultRoutingEngine` uses the first matching rule that produces a non-null routing plan. It resolves the provider classes against the configured provider instances and checks their eligibility.

This keeps amount-based provider selection inside the routing rule rather than hardcoding the amount decision inside the engine.

#### How BankSupportRule Validates Banks

`BankSupportRule` validates whether the transaction's bank identifier is supported by the configured providers.

`RoutingConfig` stores separate supported-bank collections for Provider A and Provider B.

Current configuration:

| Provider | Supported banks |
|---|---|
| Provider A | FNB, ABSA |
| Provider B | FNB, CAPITEC |

The bank support rule checks the configured bank collections and determines whether at least one provider supports the transaction's bank.

Bank matching is case-insensitive.

The rule also provides provider-specific eligibility checks used by the routing engine when evaluating the primary and fallback providers.

If neither provider supports the transaction's bank, `BankSupportRule` returns `false`. The engine immediately rejects the routing request and does not evaluate `FallbackRule`.

This prevents fallback routing from bypassing the configured bank-support restrictions.

#### When FallbackRule Is Evaluated

Fallback is not automatically evaluated for every transaction.

The engine first:

1. Evaluates the normal routing rules.
2. Obtains the routing plan.
3. Validates bank support.
4. Resolves the primary provider.
5. Checks whether the primary provider is available and supports the transaction's bank.

If the primary provider is available and eligible, it is selected and fallback is not evaluated.

If the primary provider is unavailable or ineligible, the engine evaluates `FallbackRule`.

The fallback provider identified by the routing plan must also:

- Exist in the configured provider collection.
- Be available.
- Support the transaction's bank.

If the fallback provider is eligible, it is selected and the decision records `fallbackUsed` as `true`.

If no eligible fallback provider exists, the engine returns a decision without a selected provider.

**Important:** Unsupported banks are rejected before fallback evaluation. Fallback does not override bank-support validation.

### Transaction Risk Evaluation

The risk subsystem evaluates transactions using `BasicRiskEvaluator`.

The current amount-based model assigns a risk level using configured thresholds.

| Transaction amount | Risk level |
|---|---|
| Up to R1,000.00 | LOW |
| Above R1,000.00 up to R10,000.00 | MEDIUM |
| Above R10,000.00 | HIGH |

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
- The result of each evaluated rule.
- The transaction amount and bank.
- Whether fallback selection was used.

The `DecisionLogger` provides a central place to display routing decisions and their rule-evaluation results.

The rule trace distinguishes between a rule matching and a rule not matching.

For example:

```text
Rules evaluated:
 - AmountRoutingRule: MATCH
 - BankSupportRule: MATCH
```

An unsupported bank produces:

```text
Rules evaluated:
 - AmountRoutingRule: MATCH
 - BankSupportRule: NO_MATCH
```

A fallback decision additionally records:

```text
 - FallbackRule: MATCH
```

This makes routing decisions easier to inspect and understand.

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
- Rule priority ordering.
- Routing-plan creation.
- Supported and unsupported bank handling.
- Provider availability.
- Primary provider eligibility.
- Fallback routing.
- Routing decisions and rule traces.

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

`PaymentMethod` defines the common payment workflow.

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
        +priority() int
        +routingPlan(Transaction) RoutingPlan
    }

    class AbstractRoutingRule {
        <<abstract>>
        #int priority
        +priority() int
    }

    class AmountRoutingRule {
        -RoutingConfig config
        +matches(Transaction) boolean
        +routingPlan(Transaction) RoutingPlan
    }

    class BankSupportRule {
        +matches(Transaction) boolean
        +supportsProvider(Class, Transaction) boolean
    }

    class FallbackRule {
        +matches(Transaction) boolean
    }

    class RouteDecision {
        -PaymentProvider selectedProvider
        -String reason
        -List~String~ appliedRules
        -List~String~ ruleTrace
        -BigDecimal transactionAmount
        -String bank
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

    class DecisionLogger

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
    DefaultRoutingEngine --> RoutingPlan

    RoutingRule --> Transaction
    RoutingRule --> RoutingPlan
    RoutingEngine --> Transaction

    BasicRiskEvaluator --> RoutingConfig
    DecisionLogger --> RouteDecision
```

*The diagram shows the routing architecture, including the relationship between routing rules, routing plans, provider selection, and decision traceability. `BasicRiskEvaluator` is demonstrated separately and is not currently injected into the routing engine.*

### Routing Design Responsibilities

| Component | Responsibility |
|---|---|
| `Transaction` | Represents transaction amount, bank, and timestamp |
| `RoutingEngine` | Defines the routing contract |
| `DefaultRoutingEngine` | Coordinates rule evaluation, routing plans, and provider selection |
| `RoutingConfig` | Stores routing thresholds and supported bank sets |
| `RoutingRule` | Defines a routing condition, priority, and optional routing plan |
| `AbstractRoutingRule` | Provides shared priority implementation |
| `AmountRoutingRule` | Produces the amount-based routing plan |
| `BankSupportRule` | Checks whether a bank is supported and validates provider-specific eligibility |
| `FallbackRule` | Determines whether fallback routing is permitted |
| `RoutingPlan` | Holds primary and fallback provider class references and the strategy description |
| `RouteDecision` | Records the selected provider, reason, evaluated rules, and fallback status |
| `PaymentProvider` | Defines the provider processing and availability contract |
| `ProviderA` / `ProviderB` | Provide concrete provider implementations |
| `BasicRiskEvaluator` | Evaluates transaction risk separately |
| `DecisionLogger` | Displays routing decisions and rule-evaluation traces |

### Provider Selection Flow

The current routing process follows this sequence:

1. Receive a transaction.
2. Validate the transaction reference.
3. Sort routing rules by ascending priority.
4. Evaluate normal routing rules.
5. Execute `AmountRoutingRule.matches()` and obtain its routing plan through `routingPlan()`.
6. Evaluate `BankSupportRule` to check whether at least one configured provider supports the transaction's bank.
7. Reject routing immediately if the bank is unsupported.
8. Resolve the primary provider identified by the routing plan.
9. Check primary provider availability and bank-specific eligibility.
10. Select the primary provider if it is available and eligible.
11. If the primary provider is unavailable or ineligible, evaluate `FallbackRule`.
12. Resolve and validate the fallback provider identified by the routing plan.
13. Select the fallback provider if it is available and eligible.
14. Return a `RouteDecision` describing the result.

**Important:** This flow ends with provider selection. The selected provider's `process(Transaction)` method is not currently called by `DefaultRoutingEngine`.

A successful routing decision therefore indicates provider selection, not successful payment execution.

### Complete Routing Traces

The following traces demonstrate how the engine evaluates rules and reaches its final decision.

#### Trace 1: Successful Primary Provider Selection

**Transaction details**

| Property | Value |
|---|---|
| Amount | R500.00 |
| Bank | FNB |
| Risk level | LOW |
| Primary provider | Provider A |
| Fallback provider | Provider B |

**Evaluation sequence**

1. `AmountRoutingRule` matches the non-null transaction.
2. `AmountRoutingRule.routingPlan()` compares R500.00 against the R1,000.00 threshold.
3. A routing plan is produced with Provider A as primary and Provider B as fallback.
4. `BankSupportRule` confirms that FNB is supported.
5. The engine resolves Provider A and checks its availability and bank support.
6. Provider A is available and eligible.
7. Provider A is selected. `FallbackRule` is not evaluated.

**Rule evaluation results**

```text
Rules evaluated:
 - AmountRoutingRule: MATCH
 - BankSupportRule: MATCH
```

**Final decision**

```text
Selected provider: ProviderA
Fallback used: false
Reason: Low-amount strategy: Provider A preferred. Primary provider selected.
```

#### Trace 2: Fallback Provider Selection

**Transaction details**

| Property | Value |
|---|---|
| Amount | R500.00 |
| Bank | FNB |
| Risk level | LOW |
| Primary provider | Provider A |
| Primary availability | Unavailable |
| Fallback provider | Provider B |

**Evaluation sequence**

1. `AmountRoutingRule` matches the non-null transaction.
2. `AmountRoutingRule.routingPlan()` compares R500.00 against the R1,000.00 threshold.
3. A routing plan is produced with Provider A as primary and Provider B as fallback.
4. `BankSupportRule` confirms that FNB is supported.
5. The engine resolves Provider A and checks its availability and bank support.
6. Provider A is unavailable, so the primary provider cannot be selected.
7. The engine evaluates `FallbackRule`.
8. `FallbackRule` matches and permits fallback routing.
9. The engine resolves Provider B and checks its availability and bank support.
10. Provider B is available and eligible.
11. Provider B is selected as the fallback provider.

**Rule evaluation results**

```text
Rules evaluated:
 - AmountRoutingRule: MATCH
 - BankSupportRule: MATCH
 - FallbackRule: MATCH
```

**Final decision**

```text
Selected provider: ProviderB
Fallback used: true
Reason: Low-amount strategy: Provider A preferred. Primary unavailable or ineligible; fallback provider selected.
```

These traces demonstrate that fallback selection is conditional and that the engine records the actual rule results used to reach its decision.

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

The routing engine records the selected provider, reason, evaluated rules, rule results, and whether fallback was used.

### 5. Routing Limitations

The following capabilities are not yet implemented in the routing engine:

- Calling the selected provider's `process()` method.
- Detecting an actual provider payment-processing failure.
- Attempting fallback after a failed payment-processing attempt.
- Integrating risk evaluation directly into routing decisions.
- Persisting routing decisions as an audit history.
- Supporting additional providers and banks.

`RoutingPlan` is already used by the routing engine to determine the primary and fallback provider classes. It is therefore implemented functionality, not a future improvement.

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
mvn exec:java
```

Alternatively, after compilation:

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
========== ROUTE DECISION ==========
Transaction amount: R500.00
Bank: FNB
Rules evaluated:
 - AmountRoutingRule: MATCH
 - BankSupportRule: MATCH
Selected provider: ProviderA
Fallback used: false
Reason: Low-amount strategy: Provider A preferred. Primary provider selected.
====================================

--- HIGH-VALUE TRANSACTION ---
Transaction amount: R15000.0
Bank: CAPITEC
Risk level: HIGH
========== ROUTE DECISION ==========
Transaction amount: R15000.00
Bank: CAPITEC
Rules evaluated:
 - AmountRoutingRule: MATCH
 - BankSupportRule: MATCH
Selected provider: ProviderB
Fallback used: false
Reason: High-amount strategy: Provider B preferred. Primary provider selected.
====================================

--- UNSUPPORTED BANK ---
Transaction amount: R500.0
Bank: NEDBANK
Risk level: LOW
========== ROUTE DECISION ==========
Transaction amount: R500.00
Bank: NEDBANK
Rules evaluated:
 - AmountRoutingRule: MATCH
 - BankSupportRule: NO_MATCH
Selected provider: NONE
Fallback used: false
Reason: Bank NEDBANK is not supported by configured providers. Routing rejected; fallback not permitted.
====================================

--- FALLBACK TRANSACTION ---
Transaction amount: R500.0
Bank: FNB
Risk level: LOW
========== ROUTE DECISION ==========
Transaction amount: R500.00
Bank: FNB
Rules evaluated:
 - AmountRoutingRule: MATCH
 - BankSupportRule: MATCH
 - FallbackRule: MATCH
Selected provider: ProviderB
Fallback used: true
Reason: Low-amount strategy: Provider A preferred. Primary unavailable or ineligible; fallback provider selected.
====================================

========== ROUTING DEMO COMPLETE ==========
```

## Running Tests

Run the complete test suite using:

```bash
mvn clean test
```

### Verified Test Results

The latest verified test execution completed successfully on **15 December 2026 at 13:39:04 (+02:00)**.

| Test class | Tests | Failures | Result |
|---|---:|---:|---|
| `OrderTest` | 1 | 0 | Passed |
| `PaymentMethodTest` | 6 | 0 | Passed |
| `BasicRiskEvaluatorTest` | 3 | 0 | Passed |
| `DefaultRoutingEngineTest` | 14 | 0 | Passed |
| `OrderServiceTest` | 1 | 0 | Passed |
| **Total** | **25** | **0** | **Passed** |

```text
Tests run: 25, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS

Total time: 9.557 s
Finished at: 2026-12-15T13:39:04+02:00
```

The test suite verifies the main application components, including payment validation, order operations, risk evaluation, routing-rule execution, provider eligibility, fallback selection, and routing decisions.

`git diff --check` also completed without reporting whitespace errors during the latest verification.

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

`DefaultRoutingEngine` evaluates rules in priority order, uses the routing plan to determine provider preferences, checks provider eligibility, and returns a routing decision.

### Routing Traceability

The routing decision records the selected provider, applied rules, rule-evaluation results, fallback status, and final decision explanation.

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

The routing subsystem demonstrates rule priority, routing-plan creation, bank validation, provider eligibility, conditional fallback selection, and decision traceability.

The distinction between implemented functionality and future improvements is intentional: the README documents what the application currently does while identifying the next steps toward a more integrated system.

## Author

Wesley Henry

IMI Java Trainee