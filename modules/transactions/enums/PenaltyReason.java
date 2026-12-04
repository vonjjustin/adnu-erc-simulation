package modules.transactions.enums;

public enum PenaltyReason {
    OVERTIME("Exceed 2 Hours of Use", 10.00);

    private final String label;
    private final double amount;

    PenaltyReason(String label, double amount){
        this.label = label;
        this.amount = amount;
    }

    public String getLabel() {
        return label;
    }

    public double getAmount() {
        return amount;
    }
}
