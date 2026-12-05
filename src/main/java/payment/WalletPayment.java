package payment;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class WalletPayment extends PaymentMethod {

    @Override
    protected boolean doProcess(BigDecimal amount) {
        System.out.println("Processing Wallet payment of R"
                + amount.setScale(2, RoundingMode.HALF_UP).toPlainString());
        return true;
    }

    @Override
    public String getPaymentType() {
        return "WALLET";
    }
}
