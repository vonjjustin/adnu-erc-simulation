package sessions;

import java.time.LocalDateTime;

public abstract class SessionAction {
    private final String actionId;
    private final LocalDateTime actionTime;

    public SessionAction(String actionId, LocalDateTime actionTime) {
        if (actionId == null || actionId.isBlank() || actionTime == null) {
            throw new IllegalArgumentException("Action ID and time are required.");
        }
        
        this.actionId = actionId.trim();
        this.actionTime = actionTime;
    }

    public String getActionId() {
        return actionId;
    }

    public LocalDateTime getActionTime() {
        return actionTime;
    }

    protected abstract void execute(ComputerSession session);
    public abstract String getActionType();
}
