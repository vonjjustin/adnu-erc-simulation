package Transactions;
interface Chargeable {
    double calculateCost();
}

public abstract class Charge implements Chargeable {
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
 
    @Override
    public abstract double calculateCost();
}

