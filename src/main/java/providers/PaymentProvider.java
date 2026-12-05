package providers;

import domain.Transaction;
import payment.PaymentMethod;

public interface PaymentProvider {

    boolean process(Transaction transaction);

    boolean isAvailable();
}
