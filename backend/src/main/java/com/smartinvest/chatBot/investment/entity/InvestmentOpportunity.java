
package com.smartinvest.chatBot.investment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "investment_opportunities")
public class InvestmentOpportunity {

    @Id
    @Column(name = "id", length = 30)
    private String id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "unit_price", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "units_left", nullable = false)
    private int unitsLeft;

    @Column(name = "expected_return_min", nullable = false,
            precision = 7, scale = 2)
    private BigDecimal expectedReturnMin;

    @Column(name = "expected_return_max", nullable = false,
            precision = 7, scale = 2)
    private BigDecimal expectedReturnMax;

    @Column(name = "risk", nullable = false, length = 20)
    private String risk;

    @Column(name = "lock_in_months", nullable = false)
    private int lockInMonths;

    @Column(name = "exit_description", nullable = false,
            columnDefinition = "TEXT")
    private String exitDescription;

    protected InvestmentOpportunity() {
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getUnitsLeft() {
        return unitsLeft;
    }

    public BigDecimal getExpectedReturnMin() {
        return expectedReturnMin;
    }

    public BigDecimal getExpectedReturnMax() {
        return expectedReturnMax;
    }

    public String getRisk() {
        return risk;
    }

    public int getLockInMonths() {
        return lockInMonths;
    }

    public String getExitDescription() {
        return exitDescription;
    }
}
