package Sessions;

import java.time.LocalDateTime;

public abstract class SessionAction {
    private final String actionId;
    private final LocalDateTime actionTime;

    public SessionAction(String actionId, LocalDateTime actionTime) {
        this.actionId = actionId;
        this.actionTime = actionTime;
    }

    public String getActionId() {
        return actionId;
    }

    public LocalDateTime getActionTime() {
        return actionTime;
    }

    protected abstract void execute(
        ComputerSession session
    );

    public abstract String getActionType();
}
