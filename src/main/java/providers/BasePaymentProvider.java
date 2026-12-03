package providers;

import domain.Transaction;

public abstract class BasePaymentProvider implements PaymentProvider {

    private boolean available = true;

    @Override
    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public abstract boolean process(Transaction transaction);
}