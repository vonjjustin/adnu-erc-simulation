package Sessions;

import Resources.Computer;
import Resources.Student;
import Transactions.Penalty.PenaltyReason;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ComputerSession {
    private final String sessionId;
    private final Student student;
    private Computer computer;

    private final LocalDateTime timeIn;
    private LocalDateTime currentSeatTimeIn;
    private LocalDateTime expectedTimeOut;
    private LocalDateTime actualTimeOut;
    private LocalDateTime lastEventTime;
    private LocalDateTime timerStart;

    private final ArrayList<SessionAction> actionHistory;

    private static final int SESSION_HOURS = 2;

    private static final LocalTime OPENING_TIME = LocalTime.of(9, 0);

    private static final LocalTime CLOSING_TIME = LocalTime.of(18, 0);

    // Starts a new session
    public ComputerSession(String sessionId, Student student, Computer computer, LocalDateTime timeIn) {
        Objects.requireNonNull(student);
        Objects.requireNonNull(computer);
        Objects.requireNonNull(timeIn);

        if (timeIn.getDayOfWeek() == DayOfWeek.SUNDAY
            || timeIn.toLocalTime().isBefore(OPENING_TIME)
            || !timeIn.toLocalTime().isBefore(CLOSING_TIME)) {

            throw new IllegalStateException("The ERC is currently closed.");
        }

        if (!computer.isAvailable()) {
            throw new IllegalStateException("Computer is not available.");
        }

        this.sessionId = sessionId;
        this.student = student;
        this.computer = computer;
        this.timeIn = timeIn;
        this.currentSeatTimeIn = timeIn;
        this.lastEventTime = timeIn;
        this.timerStart = timeIn;

        this.expectedTimeOut = limitToClosingTime(timeIn.plusHours(SESSION_HOURS));

        this.actualTimeOut = null;
        this.actionHistory = new ArrayList<>();

        if (!computer.occupyComputer()) {
            throw new IllegalStateException("Computer is not available.");
        }
    }

    // Prevent sessions from extending beyond closing time
    private LocalDateTime limitToClosingTime( LocalDateTime proposedTime) {
        LocalDateTime closing = timeIn.toLocalDate().atTime(CLOSING_TIME);

        if (proposedTime.isAfter(closing)) {
            return closing;
        }

        return proposedTime;
    }

    // Validate event time
    private void validateEventTime(LocalDateTime time) {

        if (time.isBefore(lastEventTime)) {
            throw new IllegalArgumentException("Event time cannot be earlier than the previous event.");
        }
    }

    // Perform a session action
    public void applyAction(SessionAction action) {

        Objects.requireNonNull(action);

        LocalDateTime actionTime = action.getActionTime();

        validateEventTime(actionTime);

        if (actualTimeOut != null) {
            throw new IllegalStateException("Session is already completed.");
        }

        if (!actionTime.isBefore(expectedTimeOut)) {
            throw new IllegalStateException("Session has reached its expiration.");
        }

        for (SessionAction previous : actionHistory) {
            if (previous.getActionId().equals(action.getActionId())) {
                throw new IllegalArgumentException("Duplicate action ID.");
            }
        }
        
        action.execute(this);

        actionHistory.add(action);
        lastEventTime = actionTime;
    }

    // Extend session by two hours
    void renewSession(LocalDateTime renewalTime) {
        LocalDateTime newExpiry = limitToClosingTime(renewalTime.plusHours(SESSION_HOURS));
    
        if (!newExpiry.isAfter(expectedTimeOut)) {
            throw new IllegalStateException("Renewal cannot extend the session further.");
        }
    
        timerStart = renewalTime;
        expectedTimeOut = newExpiry;
    }

    // Transfer to another computer
    void transferComputer(Computer newComputer, LocalDateTime transferTime) {

        Objects.requireNonNull(newComputer);

        if (newComputer == computer) {
            throw new IllegalArgumentException("Already assigned to this computer.");
        }

        if (!newComputer.isAvailable()) {
            throw new IllegalStateException("Selected computer is unavailable.");
        }

        if (!newComputer.occupyComputer()) {
            throw new IllegalStateException("Selected computer is unavailable.");
        }
        computer.releaseComputer();
    
        computer = newComputer;
    
        currentSeatTimeIn = transferTime;
        timerStart = transferTime;
    
        expectedTimeOut = limitToClosingTime(transferTime.plusHours(SESSION_HOURS));
    }

    // End computer session
    public void endSession(LocalDateTime timeOut) {

        if (actualTimeOut != null) {
            throw new IllegalStateException("Session is already completed.");
        }

        validateEventTime(timeOut);

        actualTimeOut = timeOut;
        lastEventTime = timeOut;

        computer.releaseComputer();
    }

    // Check whether the session is overdue
    public boolean isOverdue(LocalDateTime currentTime) {

        LocalDateTime referenceTime;

        if (actualTimeOut != null) {
            referenceTime = actualTimeOut;
        } else {
            referenceTime = currentTime;
        }

        return referenceTime.isAfter(expectedTimeOut);
    }

    // Calculate penalty amount
    public int getPenaltyAmount(LocalDateTime currentTime) {
        if (!isOverdue(currentTime)) return 0;
        LocalDateTime referenceTime = actualTimeOut == null ? currentTime : actualTimeOut;
        long excessMinutes = Duration.between(expectedTimeOut, referenceTime).toMinutes();
        // Use the current deadline (including renewal, transfer and closing time).
        return (int) PenaltyReason.OVERTIME.calculatePenalty(120 + Math.max(1, excessMinutes));
    }

    // Calculate total usage in minutes
    public long getElapsedMinutes(LocalDateTime currentTime) {
        LocalDateTime referenceTime = actualTimeOut == null ? currentTime : actualTimeOut;

        return Duration.between(timeIn, referenceTime).toMinutes();
    }

    // Get session status
    public String getStatus(LocalDateTime currentTime) {

        if (actualTimeOut != null) {
            return "COMPLETED";
        }

        if (isOverdue(currentTime)) {
            return "OVERDUE";
        }

        return "ACTIVE";
    }

    public LocalDateTime getTimerStart() {
        return timerStart;
    }
    
    public String getSessionId() {
        return sessionId;
    }

    public Student getStudent() {
        return student;
    }

    public Computer getComputer() {
        return computer;
    }

    public LocalDateTime getTimeIn() {
        return timeIn;
    }

    public LocalDateTime getCurrentSeatTimeIn() {
        return currentSeatTimeIn;
    }

    public LocalDateTime getExpectedTimeOut() {
        return expectedTimeOut;
    }

    public LocalDateTime getActualTimeOut() {
        return actualTimeOut;
    }

    public List<SessionAction> getActionHistory() {
        return List.copyOf(actionHistory);
    }
}
