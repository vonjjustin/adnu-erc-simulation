package transactions;

interface Chargeable {
    double calculateCost();
}

public abstract class Charge implements Chargeable {
    private final String chargeId;
    private final String description;
    private Transaction owner;

    final void attachTo(Transaction transaction) {
        if (owner != null) {
            throw new IllegalArgumentException("Charge already belongs to a transaction.");
        }
        
        owner = transaction;
    }

    static double costOf(Chargeable charge) { 
        return charge.calculateCost(); 
    }

    final boolean isAttached() { 
        return owner != null; 
    }
    
    protected Charge(String chargeId, String description) {
        if (chargeId == null || chargeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Charge ID is required.");
        }
        
        this.chargeId = chargeId.trim();
        if (description == null || description.isBlank()){
            throw new IllegalArgumentException("Charge description is required.");
        }
        this.description = description.trim();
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
