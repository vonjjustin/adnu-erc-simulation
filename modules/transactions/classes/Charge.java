package moodules.transactions.classes;

import modules.transactions.enums.*;

abstract class Charge {
    private final String chargeId;
    private final String description;
    
    protected Charge(String chargeId, String description) {
        if (chargeId == null || chargeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Charge ID is required.");
        }
        this.chargeId = chargeId.trim();
        this.description = (description == null) ? "" : description;
    }
    
    public String getChargeId() {
        return chargeId;
    }
 
    public String getDescription() {
        return description;
    }
 
    /** Each child class computes its own amount from its own fields. */
    public abstract double calculateCost();
}

