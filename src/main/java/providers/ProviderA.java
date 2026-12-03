package providers;

import domain.Transaction;

public class ProviderA extends BasePaymentProvider {

    @Override
    public boolean process(Transaction transaction) {
        if (!isAvailable()) {
            System.out.println("Provider A is unavailable.");
            return false;
        }

        System.out.println(
                "Provider A successfully processed R"
                        + transaction.getAmount()
                        + " for bank "
                        + transaction.getBank()
        );

        return true;
    }
}
