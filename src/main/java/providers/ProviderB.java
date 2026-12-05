package providers;

import domain.Transaction;

public class ProviderB extends BasePaymentProvider {

    @Override
    public boolean process(Transaction transaction) {
        if (!isAvailable()) {
            System.out.println("Provider B is unavailable.");
            return false;
        }

        System.out.println(
                "Provider B successfully processed R"
                        + transaction.getAmount()
                        + " for bank "
                        + transaction.getBank()
        );

        return true;
    }
}
