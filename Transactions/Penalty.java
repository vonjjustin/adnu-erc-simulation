package Transactions;


public class Penalty extends Charge {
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

    public enum PenaltyStatus {
        UNPAID,
        PAID,
        WAIVED
    }

    private final PenaltyReason reason;
    private final String relatedSessionId;
    private PenaltyStatus status;
    private final double amount;
    
    public Penalty(String chargeId, PenaltyReason reason, String relatedSessionId) {
        this(chargeId, reason, relatedSessionId, reason == null ? 0 : reason.getAmount());
    }

    // Freeze the actual session penalty at checkout.
    public Penalty(String chargeId, PenaltyReason reason, String relatedSessionId, double amount) {
        super(chargeId, buildDescription(reason, relatedSessionId));
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Penalty amount must be positive and finite.");
        }
        this.amount = amount;
        this.reason = reason;
        this.relatedSessionId = relatedSessionId.trim();
        this.status = PenaltyStatus.UNPAID;
    }

    private static String buildDescription(PenaltyReason reason, String relatedSessionId) { //builds the description used by Charge class
        if (reason == null){ //no reason given
            throw new IllegalArgumentException("Penalty reason is required."); 
        }
        if (relatedSessionId == null || relatedSessionId.trim().isEmpty()){ //no sessionId given or all spaces
            throw new IllegalArgumentException("Related Session Id is required."); 
        }

        return "Penalty: " + reason.getLabel() + " (session " + relatedSessionId.trim() + ")"; 
    }

    public PenaltyReason getReason() {
        return reason;
    }
 
    public String getRelatedSessionId() {
        return relatedSessionId;
    }
 
    public PenaltyStatus getStatus() {
        return status;
    }

    @Override
    public double calculateCost() {
        return (status == PenaltyStatus.WAIVED) ? 0.0 : amount;
    }

    public void markPaid(){
        if(status != PenaltyStatus.UNPAID) {
            throw new IllegalStateException("Penalty " + getChargeId() + " is already " + status + ".");
        }
        status = PenaltyStatus.PAID;
    }

    public void markWaived(){
        if(status != PenaltyStatus.UNPAID) {
            throw new IllegalStateException("Penalty " + getChargeId() + " is already " + status + ".");
        }
        status = PenaltyStatus.WAIVED;
    }

    public boolean isSameEvent(String sessionId, PenaltyReason otherReason) {
        return relatedSessionId.equalsIgnoreCase(sessionId.trim()) && reason == otherReason;
    }
}
