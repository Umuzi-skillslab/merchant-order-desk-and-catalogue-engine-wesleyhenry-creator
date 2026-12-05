
package payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import domain.Customer;
import domain.Order;
import domain.Product;

public class PaymentMethodTest {

    @Test
    void testCardPayment() {
        Order order = createOrder();

        PaymentMethod paymentMethod = new CardPayment();

        boolean result = order.checkout(paymentMethod);

        assertTrue(result);
        assertEquals("CARD", paymentMethod.getPaymentType());
    }

    @Test
    void testWalletPayment() {
        Order order = createOrder();

        PaymentMethod paymentMethod = new WalletPayment();

        boolean result = order.checkout(paymentMethod);

        assertTrue(result);
        assertEquals("WALLET", paymentMethod.getPaymentType());
    }

    @Test
    void testCorrectAmountPassedToPaymentMethod() {
        Order order = createOrder();

        RecordingPaymentMethod paymentMethod =
                new RecordingPaymentMethod();

        order.checkout(paymentMethod);

        assertEquals(
                0,
                order.calculateTotalDecimal()
                        .compareTo(paymentMethod.getReceivedAmount())
        );
    }

    @Test
    void testFailedPayment() {
        Order order = createOrder();

        PaymentMethod paymentMethod = new FailedPaymentMethod();

        boolean result = order.checkout(paymentMethod);

        assertFalse(result);
    }

    @Test
    void testZeroAmountRejected() {
        RecordingPaymentMethod paymentMethod =
                new RecordingPaymentMethod();

        boolean result = paymentMethod.processPayment(BigDecimal.ZERO);

        assertFalse(result);
    }

    @Test
    void testNegativeAmountRejected() {
        RecordingPaymentMethod paymentMethod =
                new RecordingPaymentMethod();

        boolean result = paymentMethod.processPayment(
                new BigDecimal("-100.00"));

        assertFalse(result);
    }

    private Order createOrder() {

        Customer customer = new Customer(
                1,
                "Wesley Henry",
                "wesleyhenry@umuzi.org"
        );

        Product laptop = new Product(
                1, "Laptop", new BigDecimal("12000.00"));

        Product headphones = new Product(
                2, "Headphones", new BigDecimal("1500.00"));

        Order order = new Order(1, customer);

        order.addItem(laptop, 2);
        order.addItem(headphones, 3);

        return order;
    }

    private static class RecordingPaymentMethod extends PaymentMethod {

        private BigDecimal receivedAmount;

        @Override
        protected boolean doProcess(BigDecimal amount) {
            receivedAmount = amount;
            return true;
        }

        @Override
        public String getPaymentType() {
            return "TEST";
        }

        public BigDecimal getReceivedAmount() {
            return receivedAmount;
        }
    }

    private static class FailedPaymentMethod extends PaymentMethod {

        @Override
        protected boolean doProcess(BigDecimal amount) {
            return false;
        }

        @Override
        public String getPaymentType() {
            return "FAILED PAYMENT";
        }
    }
}
