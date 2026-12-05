package Sessions;

import Resources.Computer;

import java.time.LocalDateTime;

public class SeatTransfer extends SessionAction {
    private final Computer previousComputer;
    private final Computer newComputer;

    public SeatTransfer(String actionId, LocalDateTime actionTime, Computer previousComputer, Computer newComputer) {
        super(actionId, actionTime);

        this.previousComputer = previousComputer;
        this.newComputer = newComputer;
    }

    @Override
    protected void execute(ComputerSession session) {
        if (session.getComputer() != previousComputer) {
            throw new IllegalStateException("Previous computer does not match.");
        }

        session.transferComputer(
            newComputer, getActionTime()
        );
    }

    @Override
    public String getActionType() {
        return "Seat Transfer";
    }

    public Computer getPreviousComputer() {
        return previousComputer;
    }

    public Computer getNewComputer() {
        return newComputer;
    }
}
