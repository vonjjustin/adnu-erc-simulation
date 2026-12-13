package transactions;

public class Penalty extends Charge {
    public enum PenaltyReason {
        OVERTIME("Exceed 2 Hours of Use", 10);

        private final String label;
        private final long amount;

        PenaltyReason(String label, long amount) {
            this.label = label;
            this.amount = amount;
        }

        public String getLabel() {
            return label;
        }

        public double getAmount() {
            return amount;
        }

        public long calculateOverduePenalty(long excessMinutes) {
            if (excessMinutes <= 0) return 0;
            return Math.multiplyExact(excessMinutes / 60 + 1, amount);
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

    public Penalty(String chargeId, PenaltyReason reason, String relatedSessionId, double amount) {
        super(chargeId, buildDescription(reason, relatedSessionId));

        if (!Double.isFinite(amount) || amount <= 0 || amount > 1_000_000_000_000.0) {
            throw new IllegalArgumentException("Penalty amount must be positive and finite.");
        }

        try { 
            java.math.BigDecimal.valueOf(amount).setScale(2, java.math.RoundingMode.UNNECESSARY); 
        } catch (ArithmeticException e) { 
            throw new IllegalArgumentException("Penalty amount must have at most two decimal places."); 
        }
        this.amount = amount;
        this.reason = reason;
        this.relatedSessionId = relatedSessionId.trim();
        this.status = PenaltyStatus.UNPAID;
    }

    private static String buildDescription(PenaltyReason reason, String relatedSessionId) {
        if (reason == null){
            throw new IllegalArgumentException("Penalty reason is required.");
        }

        if (relatedSessionId == null || relatedSessionId.trim().isEmpty()){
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

    public double getAssessedAmount() { 
        return amount; 
    }

    public PenaltyStatus getStatus() {
        return status;
    }

    @Override
    public double calculateCost() {
        return (status == PenaltyStatus.WAIVED) ? 0.0 : amount;
    }

    public void markPaid() { 
        if (isAttached()) throw new IllegalStateException("Settle via the transaction.");
        changeStatus(PenaltyStatus.PAID); 
    }

    public void markWaived() { 
        if (isAttached()) throw new IllegalStateException("Waive via the transaction.");
        changeStatus(PenaltyStatus.WAIVED); 
    }

    void settleFromTransaction() { 
        changeStatus(PenaltyStatus.PAID); 
    }
    
    void waiveFromTransaction() { 
        changeStatus(PenaltyStatus.WAIVED); 
    }

    private void changeStatus(PenaltyStatus target) {
        if(status != PenaltyStatus.UNPAID) {
            throw new IllegalStateException("Penalty " + getChargeId() + " is already " + status + ".");
        }
        
        status = target;
    }

    public boolean isSameEvent(String sessionId, PenaltyReason otherReason) {
        return sessionId != null && relatedSessionId.equalsIgnoreCase(sessionId.trim()) && reason == otherReason;
    }
}
