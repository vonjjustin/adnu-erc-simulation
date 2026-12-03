package moodules.transactions.classes;

import modules.transactions.enums.*;

public class Penalty extends Charge {
    private final PenaltyReason reason;
    private final String relatedSessionId;
    private PenaltyStatus status;
    
    public Penalty(String chargeId, PenaltyReason reason, String relatedSessionId) {
        super(chargeId, buildDescription(reason, relatedSessionId));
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
        return (status == PenaltyStatus.WAIVED) ? 0.0 : reason.getAmount();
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
