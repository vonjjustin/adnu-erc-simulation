package Sessions;

import java.time.LocalDateTime;

public class SessionRenewal extends SessionAction {

    public SessionRenewal(String actionId, LocalDateTime actionTime) {
        super(actionId, actionTime);
    }

    @Override
    protected void execute(ComputerSession session) {
        session.renewSession(getActionTime());
    }

    @Override
    public String getActionType() {
        return "Session Renewal";
    }
}
