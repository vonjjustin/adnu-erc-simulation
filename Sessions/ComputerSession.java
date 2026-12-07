package sessions;

import resources.Computer;
import resources.Student;
import transactions.Penalty.PenaltyReason;

import java.time.LocalDateTime;
import java.time.Duration;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ComputerSession {
    private final String sessionId;
    private final Student student;
    private Computer computer;
    private final Object ownershipToken = new Object();
    public enum SessionStatus { ACTIVE, EXPIRED, OVERDUE, COMPLETED }

    private final LocalDateTime startTime;
    private LocalDateTime currentSeatStartTime;
    private LocalDateTime scheduledEndTime;
    private LocalDateTime endTime;
    private LocalDateTime lastEventTime;

    private final List<SessionAction> actionHistory = new ArrayList<>();

    public static final int SESSION_MINUTES = 120;
    private static final LocalTime OPENING_TIME = LocalTime.of(9, 0);
    private static final LocalTime CLOSING_TIME = LocalTime.of(18, 0);

    public static boolean isOpen(LocalDateTime time) {
        return time.getDayOfWeek() != DayOfWeek.SUNDAY && !time.toLocalTime().isBefore(OPENING_TIME) && time.toLocalTime().isBefore(CLOSING_TIME);
    }

    private LocalDateTime calculateDeadline(LocalDateTime eventTime) {
        LocalDateTime proposed = eventTime.plusMinutes(SESSION_MINUTES);
        LocalDateTime closing = startTime.toLocalDate().atTime(CLOSING_TIME);
        return proposed.isAfter(closing) ? closing : proposed;
    }

    public ComputerSession(String sessionId, Student student, Computer computer, LocalDateTime startTime) {
        Objects.requireNonNull(student);
        Objects.requireNonNull(computer);
        Objects.requireNonNull(startTime);

        if (!isOpen(startTime)) {
            throw new IllegalStateException("The ERC is currently closed.");
        }

        if (sessionId == null || sessionId.isBlank()) throw new IllegalArgumentException("Session ID is required.");
        this.sessionId = sessionId.trim();
        this.student = student;
        this.computer = computer;
        this.startTime = startTime;
        this.currentSeatStartTime = startTime;
        this.lastEventTime = startTime;

        this.scheduledEndTime = calculateDeadline(startTime);

        if (!computer.occupyForSession(ownershipToken)) {
            throw new IllegalStateException("Computer is not available.");
        }
    }

    private void validateEventTime(LocalDateTime time) {
        if (time == null || time.isBefore(lastEventTime)) {
            throw new IllegalArgumentException("Event time cannot be earlier than the previous event.");
        }
    }

    public void applyAction(SessionAction action) {
        Objects.requireNonNull(action);
        LocalDateTime actionTime = action.getActionTime();
        validateEventTime(actionTime);

        if (endTime != null) {
            throw new IllegalStateException("Session is already completed.");
        }

        if (!actionTime.isBefore(scheduledEndTime)) {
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

    void renewSession(LocalDateTime renewalTime) {
        LocalDateTime newExpiry = calculateDeadline(renewalTime);

        if (!newExpiry.isAfter(scheduledEndTime)) {
            throw new IllegalStateException("Renewal cannot extend the session further.");
        }

        scheduledEndTime = newExpiry;
    }

    void transferComputer(Computer newComputer, LocalDateTime transferTime) {
        Objects.requireNonNull(newComputer);

        if (newComputer == computer) {
            throw new IllegalArgumentException("Already assigned to this computer.");
        }

        if (!newComputer.occupyForSession(ownershipToken)) {
            throw new IllegalStateException("Selected computer is unavailable.");
        }

        computer.releaseForSession(ownershipToken);
        computer = newComputer;
        currentSeatStartTime = transferTime;
        scheduledEndTime = calculateDeadline(transferTime);
    }

    public void endSession(LocalDateTime timeOut) {
        if (endTime != null) {
            throw new IllegalStateException("Session is already completed.");
        }

        validateEventTime(timeOut);
        endTime = timeOut;
        lastEventTime = timeOut;
        computer.releaseForSession(ownershipToken);
    }

    public boolean isOverdue(LocalDateTime currentTime) {
        return getEffectiveTime(currentTime).isAfter(scheduledEndTime);
    }

    public long getPenaltyAmount(LocalDateTime currentTime) {
        if (!isOverdue(currentTime)) return 0;
        LocalDateTime effectiveTime = getEffectiveTime(currentTime);
        long excessMinutes = Duration.between(scheduledEndTime, effectiveTime).toMinutes();
        return PenaltyReason.OVERTIME.calculateOverduePenalty(Math.max(1, excessMinutes));
    }

    public long getElapsedMinutes(LocalDateTime currentTime) {
        LocalDateTime effectiveTime = getEffectiveTime(currentTime);
        return Math.max(0, Duration.between(startTime, effectiveTime).toMinutes());
    }

    public SessionStatus getSessionStatus(LocalDateTime currentTime) {
        if (endTime != null) {
            return SessionStatus.COMPLETED;
        }

        if (isOverdue(currentTime)) {
            return SessionStatus.OVERDUE;
        }

        return getEffectiveTime(currentTime).equals(scheduledEndTime) ? SessionStatus.EXPIRED : SessionStatus.ACTIVE;
    }

    public String getStatus(LocalDateTime currentTime) {
        SessionStatus status = getSessionStatus(currentTime);
        // Keep the original display label at the exact deadline; actions still reject expiration.
        return status == SessionStatus.EXPIRED ? SessionStatus.ACTIVE.name() : status.name();
    }

    public boolean isCompleted() { 
        return endTime != null; 
    }

    private LocalDateTime getEffectiveTime(LocalDateTime currentTime) {
        return endTime == null ? currentTime : endTime;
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

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getCurrentSeatStartTime() {
        return currentSeatStartTime;
    }

    public LocalDateTime getScheduledEndTime() {
        return scheduledEndTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public List<SessionAction> getActionHistory() {
        return List.copyOf(actionHistory);
    }
}