package config;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * Placeholder for routing configuration
 * (Capstone 3 — load from env/file later).
 */
public class RoutingConfig {

    private BigDecimal lowAmountThreshold;

    private Set<String> providerABanks;

    private Set<String> providerBBanks;

    public RoutingConfig() {
        this.lowAmountThreshold = new BigDecimal("1000.00");

        this.providerABanks = new HashSet<>();
        this.providerBBanks = new HashSet<>();
    }

    public BigDecimal getLowAmountThreshold() {
        return lowAmountThreshold;
    }

    public void setLowAmountThreshold(BigDecimal lowAmountThreshold) {
        if (lowAmountThreshold == null
                || lowAmountThreshold.signum() < 0) {
            throw new IllegalArgumentException(
                    "Low amount threshold cannot be null or negative");
        }

        this.lowAmountThreshold = lowAmountThreshold;
    }

    public Set<String> getProviderABanks() {
        return providerABanks;
    }

    public void setProviderABanks(Set<String> providerABanks) {
        this.providerABanks = new HashSet<>(providerABanks);
    }

    public Set<String> getProviderBBanks() {
        return providerBBanks;
    }

    public void setProviderBBanks(Set<String> providerBBanks) {
        this.providerBBanks = new HashSet<>(providerBBanks);
    }
}
