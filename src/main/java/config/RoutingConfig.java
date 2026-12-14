
package config;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

public class RoutingConfig {

    private BigDecimal lowAmountThreshold =
            new BigDecimal("1000.00");

    private BigDecimal lowRiskLimit =
            new BigDecimal("1000.00");

    private BigDecimal mediumRiskLimit =
            new BigDecimal("10000.00");

    private Set<String> providerABanks = new HashSet<>();
    private Set<String> providerBBanks = new HashSet<>();

    public BigDecimal getLowAmountThreshold() {
        return lowAmountThreshold;
    }

    public void setLowAmountThreshold(BigDecimal value) {
        validateNonNegative(value, "Low amount threshold");
        this.lowAmountThreshold = value;
    }

    public BigDecimal getLowRiskLimit() {
        return lowRiskLimit;
    }

    public void setLowRiskLimit(BigDecimal value) {
        validateNonNegative(value, "Low risk limit");

        if (value.compareTo(mediumRiskLimit) > 0) {
            throw new IllegalArgumentException(
                    "Low risk limit cannot exceed medium risk limit");
        }

        this.lowRiskLimit = value;
    }

    public BigDecimal getMediumRiskLimit() {
        return mediumRiskLimit;
    }

    public void setMediumRiskLimit(BigDecimal value) {
        validateNonNegative(value, "Medium risk limit");

        if (value.compareTo(lowRiskLimit) < 0) {
            throw new IllegalArgumentException(
                    "Medium risk limit cannot be below low risk limit");
        }

        this.mediumRiskLimit = value;
    }

    public Set<String> getProviderABanks() {
        return new HashSet<>(providerABanks);
    }

    public void setProviderABanks(Set<String> banks) {
        if (banks == null) {
            throw new IllegalArgumentException(
                    "Provider A banks cannot be null");
        }
        this.providerABanks = new HashSet<>(banks);
    }

    public Set<String> getProviderBBanks() {
        return new HashSet<>(providerBBanks);
    }

    public void setProviderBBanks(Set<String> banks) {
        if (banks == null) {
            throw new IllegalArgumentException(
                    "Provider B banks cannot be null");
        }
        this.providerBBanks = new HashSet<>(banks);
    }

    private void validateNonNegative(BigDecimal value, String name) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(
                    name + " cannot be null or negative");
        }
    }
}
