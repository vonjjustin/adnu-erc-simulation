package app;

import Resources.*;
import Resources.*;
import Resources.ComputerLayout;
import Sessions.*;
import Transactions.*;
import Transactions.Penalty.PenaltyReason;
import Transactions.Penalty.PenaltyStatus;
import Transactions.Transaction.TransactionStatus;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import static app.Dashboard.*;

/** Shared simulation state, clock, session operations and transaction records. */
public final class ERCSystem {
    volatile long simulatedMinutes = 0;
    final ArrayList<ComputerSession> sessions = new ArrayList<>();
    private int nextAction = 1;
    private static final int SESSION_ROWS_PER_PAGE = 8;
    private final Dashboard dashboard;
    private final ComputerLayout computerLayout = new ComputerLayout();
    private final Printer printer = new Printer("PRINTER01");
    private final Scanner scanner;
    private final ERCMenu menu;
    private final LocalDateTime simulationBase;

    public ERCSystem(Scanner scanner, String[] args) {
        this.scanner = scanner;
        LocalDateTime base = null;
        for (String arg : args) if (arg.startsWith("--start=")) base = LocalDateTime.parse(arg.substring(8));
        simulationBase = base;
        dashboard = new Dashboard(this, args);
        menu = new ERCMenu(scanner, this, dashboard);
    }
    public ComputerLayout getComputerLayout() { return computerLayout; }
    public Printer getPrinter() { return printer; }
    public List<ComputerSession> getSessions() { synchronized (sessions) { return List.copyOf(sessions); } }
    boolean isSimulated() { return simulationBase != null || simulatedMinutes != 0; }

    public LocalDateTime philippinesNow() {
        return ZonedDateTime.now(PH_ZONE).toLocalDateTime();
    }

    public LocalDateTime sessionNow() {
        return (simulationBase == null ? philippinesNow() : simulationBase).plusMinutes(simulatedMinutes);
    }

    public boolean isOpen(LocalDateTime time) {
        return time.getDayOfWeek() != DayOfWeek.SUNDAY
            && !time.toLocalTime().isBefore(LocalTime.of(9, 0))
            && time.toLocalTime().isBefore(LocalTime.of(18, 0));
    }

    private void computerSessions(Scanner scanner, ComputerLayout computerLayout) {
        // Pin the dashboard above the session workspace while allowing the
        // lower area to scroll. Use absolute cursor coordinates for the clock.
        synchronized (sessions) {
            if (dashboard.isLiveTerminal()) {
                System.out.print("\u001B[?6l\u001B[" + CONTENT_ROW + ";r");
            }
            dashboard.clearScreen();
        }
        try {
            runComputerSessions(scanner, computerLayout);
        } finally {
            synchronized (sessions) {
                if (dashboard.isLiveTerminal()) {
                    System.out.print("\u001B[r\u001B[?6l");
                }
                dashboard.clearScreen();
            }
        }
    }

    private void runComputerSessions(Scanner scanner, ComputerLayout computerLayout) {
        int choice;
        do {
            dashboard.clearScreen();
            System.out.println("\n========== COMPUTER SESSIONS ==========");
            System.out.println("[1] Start Session");
            System.out.println("[2] View Active Sessions");
            System.out.println("[3] Renew Session");
            System.out.println("[4] Transfer Seat");
            System.out.println("[5] End Session");
            System.out.println("[6] View Session History");
            System.out.println("[0] Back to Dashboard");
            System.out.print("Select option: ");
            if (!scanner.hasNextLine()) return;
            try {
                choice = readInt(scanner, "");
                dashboard.clearScreen();
                if ((choice == 1 || choice == 3 || choice == 4) && !isOpen(sessionNow())) {
                    throw new IllegalStateException("The ERC is currently closed. New sessions, renewals and transfers are unavailable.");
                }
                switch (choice) {
                    case 1: {
                        String studentId = readText(scanner, "Student ID: ");
                        for (ComputerSession existing : sessions) {
                            if (existing.getActualTimeOut() == null
                                && existing.getStudent().getStudentId().equals(studentId)) {
                                throw new IllegalStateException("Student already has an unfinished session.");
                            }
                        }
                        Computer computer;

                        while (true) {
                            try {
                                computer = selectComputer(scanner, computerLayout, "Seat number: ");
                                break;
                            } catch (IllegalArgumentException e) {
                                dashboard.printUI(RED + "Error: " + e.getMessage() + RESET + "\n");
                            }
                        }
                        
                        Student student = getOrCreateStudent(studentId);
                        ComputerSession session;
                        synchronized (sessions) {
                            session = new ComputerSession(
                                String.format("SES-%03d", sessions.size() + 1), student, computer, sessionNow());
                            sessions.add(session);
                        }
                        dashboard.refreshComputerLayout(computerLayout);
                        displaySessionDetails(session, sessionNow(), "Session started successfully.");
                        break;
                    }
                    case 2:
                        viewSessionTable(scanner, true);
                        break;
                    case 3: {
                        ComputerSession session = findSessionBySeat(scanner);
                        SessionAction renewal = new SessionRenewal(actionId(), sessionNow());
                        synchronized (sessions) {
                            session.applyAction(renewal);
                        }
                        nextAction++;
                        displaySessionDetails(session, sessionNow(), "Session renewed successfully.");
                        break;
                    }
                    case 4: {
                        ComputerSession session = findSessionBySeat(scanner);
                        Computer newComputer = selectComputer(scanner, computerLayout, "New seat number: ");
                        SessionAction transfer = new SeatTransfer(actionId(), sessionNow(),
                            session.getComputer(), newComputer);
                        synchronized (sessions) {
                            session.applyAction(transfer);
                        }
                        dashboard.refreshComputerLayout(computerLayout);
                        nextAction++;
                        displaySessionDetails(session, sessionNow(), "Seat transferred successfully.");
                        break;
                    }
                    case 5: {
                        ComputerSession session = findSessionBySeat(scanner);
                        synchronized (sessions) {
                            session.endSession(sessionNow());
                            recordSessionPenalty(session);
                        }
                        dashboard.refreshComputerLayout(computerLayout);
                        displaySessionDetails(session, sessionNow(), "Session completed successfully.");
                        break;
                    }
                    case 6:
                        viewSessionTable(scanner, false);
                        break;
                    case 0:
                        return;
                    default:
                        System.out.println("Invalid menu option!");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
                choice = -1;
            }
            // Keep the session result until ENTER, then clear the lower workspace.
            if (!dashboard.pause(scanner)) return;
        } while (choice != 0);
    }

    // Clear only the session workspace, not the pinned dashboard.
    private void renderSessionResult(String text) {
        synchronized (sessions) {
            dashboard.clearScreen();
            dashboard.printUI(text + "\n");
        }
    }

    private String actionId() {
        return String.format("ACT-%03d", nextAction);
    }

    private Computer selectComputer(Scanner scanner, ComputerLayout layout, String prompt) {
        Computer computer = layout.getCompSeat(readInt(scanner, prompt));
        if (computer == null) throw new IllegalArgumentException("Seat must be from 1 to 32.");
        return computer;
    }

    private ComputerSession findSessionBySeat(Scanner scanner) {
        int seatNumber = readInt(scanner, "Current seat number: ");
        if (seatNumber < 1 || seatNumber > 32) {
            throw new IllegalArgumentException("Seat must be from 1 to 32.");
        }

        synchronized (sessions) {
            for (ComputerSession session : sessions) {
                if (session.getActualTimeOut() == null
                    && session.getComputer().getSeatNumber() == seatNumber) {
                    return session;
                }
            }
        }
        throw new IllegalArgumentException(
            "No active session found on seat " + seatNumber + ".");
    }

    private void displaySessionDetails(ComputerSession session, LocalDateTime now, String message) {
        synchronized (sessions) {
            String status = session.getStatus(now);
            String[][] details = {
                {"Session ID", session.getSessionId()},
                {"Student ID", session.getStudent().getStudentId()},
                {"Seat Number", String.format(Locale.ENGLISH, "%02d", session.getComputer().getSeatNumber())},
                {"Original Time-In", session.getTimeIn().format(FORMAT)},
                {"Current Seat Time-In", session.getCurrentSeatTimeIn().format(FORMAT)},
                {"Expected Time-Out", session.getExpectedTimeOut().format(FORMAT)},
                {"Status", status},
                {"Actual Time-Out", session.getActualTimeOut() == null
                    ? "-" : session.getActualTimeOut().format(FORMAT)},
                {"Total Usage", session.getElapsedMinutes(now) + " minutes"},
                {"Penalty", "PHP " + session.getPenaltyAmount(now)}
            };

            int labelWidth = 21;
            int valueWidth = 28;
            for (String[] detail : details) {
                valueWidth = Math.max(valueWidth, detail[1].length());
            }
            String rowFormat = "| %-" + labelWidth + "s | %-" + valueWidth + "s |%n";
            String line = "+" + "-".repeat(labelWidth + 2)
                + "+" + "-".repeat(valueWidth + 2) + "+";
            StringBuilder table = new StringBuilder();
            table.append(GREEN).append(message).append(RESET).append("\n")
                .append(CYAN).append(BOLD)
                .append(dashboard.center("SESSION DETAILS")).append(RESET).append("\n")
                .append(WHITE).append(line).append("\n")
                .append(String.format(Locale.ENGLISH, rowFormat, "Information", "Details"))
                .append(line).append("\n");

            for (String[] detail : details) {
                if (detail[0].equals("Status")) {
                    table.append(String.format(Locale.ENGLISH, "| %-" + labelWidth + "s | ", detail[0]))
                        .append(dashboard.formatStatus(status, valueWidth)).append(" |\n");
                } else {
                    table.append(String.format(Locale.ENGLISH, rowFormat, detail[0], detail[1]));
                }
            }
            table.append(line).append(RESET).append("\n");
            renderSessionResult(table.toString());
        }
    }

    private boolean occurredToday(ComputerSession session, LocalDateTime now) {
        LocalDateTime dayStart = now.toLocalDate().atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        LocalDateTime timeIn = session.getTimeIn();
        LocalDateTime timeOut = session.getActualTimeOut();
        return !timeIn.isBefore(dayStart) && timeIn.isBefore(dayEnd)
            || timeIn.isBefore(dayStart) && (timeOut == null || timeOut.isAfter(dayStart));
    }

    private void viewSessionTable(Scanner scanner, boolean activeOnly) {
        ArrayList<String> rows = new ArrayList<>();
        String line;
        String header;
        String date;

        synchronized (sessions) {
            LocalDateTime now = sessionNow();
            date = now.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH));
            ArrayList<ComputerSession> records = new ArrayList<>();
            int idWidth = 11;
            for (ComputerSession session : sessions) {
                if (activeOnly ? session.getActualTimeOut() == null
                    : occurredToday(session, now)) {
                    records.add(session);
                    idWidth = Math.max(idWidth, session.getStudent().getStudentId().length());
                }
            }

            String rowPrefix = "| %-" + idWidth + "s | %4s | %-8s | %-8s | ";
            line = "+" + "-".repeat(idWidth + 2)
                + "+------+----------+----------+-----------+";
            header = String.format(Locale.ENGLISH, rowPrefix + "%-9s |%n",
                "Student ID", "Seat", "Time In", "Time Out", "Status");

            for (ComputerSession session : records) {
                LocalDateTime timeOut = session.getActualTimeOut() == null
                    ? session.getExpectedTimeOut() : session.getActualTimeOut();
                rows.add(String.format(Locale.ENGLISH, rowPrefix,
                    session.getStudent().getStudentId(),
                    String.format(Locale.ENGLISH, "%02d", session.getComputer().getSeatNumber()),
                    session.getTimeIn().format(FORMAT), timeOut.format(FORMAT))
                    + dashboard.formatStatus(session.getStatus(now), 9) + " |\n");
            }
        }

        int pageCount = Math.max(1, (rows.size() + SESSION_ROWS_PER_PAGE - 1)
            / SESSION_ROWS_PER_PAGE);
        for (int page = 0; page < pageCount; page++) {
            StringBuilder table = new StringBuilder();
            table.append(CYAN).append(BOLD)
                .append(dashboard.center(activeOnly ? "ACTIVE SESSIONS" : "SESSION HISTORY"))
                .append(RESET).append("\n");
            if (!activeOnly) {
                table.append(WHITE).append(dashboard.center(date)).append(RESET).append("\n");
            }
            table.append(WHITE).append(line).append("\n")
                .append(header).append(line).append("\n");

            int start = page * SESSION_ROWS_PER_PAGE;
            int end = Math.min(start + SESSION_ROWS_PER_PAGE, rows.size());
            for (int i = start; i < end; i++) {
                table.append(rows.get(i));
            }
            if (rows.isEmpty()) {
                table.append(String.format(Locale.ENGLISH, "| %-" + (line.length() - 4) + "s |%n",
                    activeOnly ? "No active sessions found." : "No sessions found for today."));
            }
            table.append(line).append(RESET).append("\n")
                .append(activeOnly ? "Total active sessions: " : "Total sessions today: ")
                .append(rows.size()).append("\n");
            if (pageCount > 1) {
                table.append("Page ").append(page + 1).append(" of ").append(pageCount)
                    .append(" | Records ").append(start + 1).append("-").append(end)
                    .append(" of ").append(rows.size()).append("\n");
            }
            renderSessionResult(table.toString());

            if (page + 1 < pageCount) {
                System.out.print("Press ENTER for next page...");
                System.out.flush();
                if (!scanner.hasNextLine()) return;
                scanner.nextLine();
            }
        }
    }

    private String readText(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) throw new IllegalStateException("End of input.");
        String value = scanner.nextLine().trim();
        if (value.isEmpty()) throw new IllegalArgumentException("Input cannot be empty.");
        return value;
    }

    private int readInt(Scanner scanner, String prompt) {
        try {
            return Integer.parseInt(readText(scanner, prompt));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid number.");
        }
    }

    public static void displaySession(ComputerSession session, LocalDateTime currentTime) {
        System.out.println("Session ID: " + session.getSessionId());
        System.out.println("Student ID: " + session.getStudent().getStudentId());
        System.out.printf("Computer: %02d%n", session.getComputer().getSeatNumber());
        System.out.println("Original Time-In: " + session.getTimeIn().format(FORMAT));
        System.out.println("Current Seat Time-In: " + session.getCurrentSeatTimeIn().format(FORMAT));
        System.out.println("Expected Time-Out: " + session.getExpectedTimeOut().format(FORMAT));
        System.out.println("Status: " + session.getStatus(currentTime));
        if (session.getActualTimeOut() != null) {
            System.out.println("Actual Time-Out: " + session.getActualTimeOut().format(FORMAT));
        }
        System.out.println("Total Usage: " + session.getElapsedMinutes(currentTime) + " minutes");
        System.out.println("Penalty: PHP " + session.getPenaltyAmount(currentTime));
    }

    private final Map<String, Student> students = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private int nextTransaction = 1;
    private int nextCharge = 1;

    public Student getOrCreateStudent(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        return students.computeIfAbsent(studentId.trim(), Student::new);
    }

    public String nextChargeId(String prefix) {
        return String.format("%s-%03d", prefix, nextCharge++);
    }

    public Transaction createTransaction(Student student, Charge charge) {
        Transaction transaction = new Transaction(String.format("TXN-%03d", nextTransaction), student);
        transaction.addCharge(charge);
        transactions.add(transaction);
        nextTransaction++;
        return transaction;
    }

    /** One penalty transaction per completed overdue session; never duplicate it. */
    public Transaction recordSessionPenalty(ComputerSession session) {
        if (session.getActualTimeOut() == null) {
            throw new IllegalStateException("End the session before recording a penalty.");
        }
        for (Transaction transaction : transactions) {
            if (transaction.containsPenaltyFor(session.getSessionId(), PenaltyReason.OVERTIME)) {
                return transaction;
            }
        }
        int amount = session.getPenaltyAmount(session.getActualTimeOut());
        if (amount == 0) return null;
        return createTransaction(session.getStudent(), new Penalty(nextChargeId("PEN"),
            PenaltyReason.OVERTIME, session.getSessionId(), amount));
    }

    public List<Transaction> getTransactions() {
        return List.copyOf(transactions);
    }

    public List<Transaction> getPendingPenalties(String studentId) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction transaction : transactions) {
            if (transaction.getStatus() != TransactionStatus.PENDING
                || (studentId != null && !transaction.getStudent().getStudentId().equals(studentId))) continue;
            for (Charge charge : transaction.getCharges()) {
                if (charge instanceof Penalty && ((Penalty) charge).getStatus() == PenaltyStatus.UNPAID) {
                    result.add(transaction);
                    break;
                }
            }
        }
        return result;
    }
    public List<Transaction> getPendingPenalties() { return getPendingPenalties(null); }

    public void run() {
        dashboard.initializeScreen(computerLayout);
        Thread clock = dashboard.isLiveTerminal() ? dashboard.startLiveClock(computerLayout) : null;
        try {
            while (true) {
                dashboard.displayDashboard(computerLayout);
                dashboard.printUI(CYAN + BOLD + "Select option: " + RESET);
                if (!scanner.hasNextLine()) break;
                int choice = -1;
                boolean needsPause = true;
                try {
                    choice = readInt(scanner, "");
                    dashboard.clearScreen();
                    switch (choice) {
                        case 0: System.out.println("Exiting ERC System..."); return;
                        case 1: computerSessions(scanner, computerLayout); needsPause = false; break;
                        case 2:
                            dashboard.openResultScreen();
                            if (!isOpen(sessionNow())) System.out.println("The ERC is currently CLOSED. Document Services are unavailable.");
                            else { menu.documentServices(); needsPause = false; }
                            break;
                        case 3: dashboard.openResultScreen(); menu.penaltySettlement(); break;
                        case 4: dashboard.openResultScreen(); menu.resourceManagement(); needsPause = false; break;
                        case 5: dashboard.openResultScreen(); menu.showReports(); needsPause = false; break;
                        case 6:
                            int minutes = readInt(scanner, "Minutes to advance: ");
                            if (minutes <= 0) throw new IllegalArgumentException("Enter positive minutes.");
                            simulatedMinutes += minutes;
                            dashboard.refreshComputerLayout(computerLayout);
                            System.out.println("Simulated session time: " + sessionNow().format(CLOCK_FORMAT));
                            break;
                        default: System.out.println("Invalid menu option!");
                    }
                } catch (IllegalArgumentException | IllegalStateException e) {
                    System.out.println("Error: " + e.getMessage());
                } finally {
                    // On exit, terminal cleanup is performed below.
                    if (choice != 0 && needsPause) dashboard.pause(scanner);
                    if (choice != 0) dashboard.restoreDashboard(computerLayout);
                }
            }
        } finally {
            dashboard.stopLiveClock(clock);
            if (dashboard.isLiveTerminal()) System.out.print(RESET + "\u001B[r\u001B[?6l");
            System.out.flush();
        }
    }
}