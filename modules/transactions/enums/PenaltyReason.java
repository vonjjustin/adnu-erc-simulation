package modules.transactions.enums;

public enum PenaltyReason {
    OVERTIME("Exceed 2 Hours of Use", 10.00);

    private final String label;
    private final double amount;

    PenaltyReason(String label, double amount) {
        this.label = label;
        this.amount = amount;
    }

    public String getLabel() {
        return label;
    }

    public double getAmount() {
        return amount;
    }

    // Calculate penalty based on total minutes of use
    public double calculatePenalty(long totalMinutes) {
        if (totalMinutes <= 120) {
            return 0.00;
        }

        long excessMinutes = totalMinutes - 120;
        long penaltyHours = (excessMinutes / 60) + 1;

        return penaltyHours * amount;
    }
}
