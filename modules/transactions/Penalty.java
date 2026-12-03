package moodules.transactions;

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
}