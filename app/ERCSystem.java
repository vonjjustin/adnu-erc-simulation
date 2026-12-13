package app;

import resources.*;
import sessions.*;
import transactions.*;
import transactions.Penalty.PenaltyReason;
import transactions.Penalty.PenaltyStatus;
import transactions.Transaction.TransactionStatus;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import static app.Dashboard.*;

public final class ERCSystem {
    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            new ERCSystem(scanner, args).run();
        } catch (IllegalArgumentException e) {
            System.err.println("Startup error: " + e.getMessage());
            System.exit(2);
        }
    }

    private volatile long simulatedMinutes = 0;
    private final List<ComputerSession> sessions = new ArrayList<>();
    private final Object sessionLock = new Object();
    private int nextAction = 1;
    private static final int SESSION_ROWS_PER_PAGE = 8;
    private final Dashboard dashboard;
    private final ComputerInventory computerInventory = new ComputerInventory();
    private final Printer printer = new Printer("PRINTER01");
    private final Scanner scanner;
    private final ERCMenu menu;
    private final LocalDateTime simulationBase;

    private final Map<String, Student> students = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private int nextTransaction = 1;
    private int nextCharge = 1;

    public ERCSystem(Scanner scanner, String[] args) {
        this.scanner = Objects.requireNonNull(scanner);
        LocalDateTime base = null;
        for (String arg : args) {
            if (arg.startsWith("--start=")) {
                try { 
                    base = LocalDateTime.parse(arg.substring(8)); 
                } catch (java.time.format.DateTimeParseException e) { 
                    throw new IllegalArgumentException("Invalid start time. Expected YYYY-MM-DDTHH:MM."); 
                }
                
                if (base.getYear() < 1900 || base.getYear() > 9998) {
                    throw new IllegalArgumentException("Start year must be 1900-9998.");
                }
            } else if (!arg.equals("--plain") && !arg.equals("--live")) {
                throw new IllegalArgumentException("Unknown option: " + arg);
            }
        }
        
        simulationBase = base;
        dashboard = new Dashboard(this, args);
        menu = new ERCMenu(scanner, this, dashboard);
    }

    public ComputerInventory getComputerInventory() { 
        return computerInventory; 
    }
    
    public Printer getPrinter() { 
        return printer; 
    }
    
    public List<ComputerSession> getSessions() { 
        synchronized (sessionLock) { 
            return List.copyOf(sessions); 
        } 
    }
    
    Object sessionLock() { 
        return sessionLock; 
    }
    
    boolean isSimulated() { 
        return simulationBase != null || simulatedMinutes != 0; 
    }

    public LocalDateTime philippinesNow() {
        return ZonedDateTime.now(PH_ZONE).toLocalDateTime();
    }

    public LocalDateTime sessionNow() {
        return (simulationBase == null ? philippinesNow() : simulationBase).plusMinutes(simulatedMinutes);
    }

    public boolean isOpen(LocalDateTime time) {
        return ComputerSession.isOpen(time);
    }

    private void computerSessions() {
        synchronized (sessionLock) {
            if (dashboard.isLiveTerminal()) {
                System.out.print("\u001B[?6l\u001B[" + CONTENT_ROW + ";r");
            }
            dashboard.clearScreen();
        }
        try {
            runComputerSessions();
        } finally {
            synchronized (sessionLock) {
                if (dashboard.isLiveTerminal()) {
                    System.out.print("\u001B[r\u001B[?6l");
                }
                dashboard.clearScreen();
            }
        }
    }

    private void runComputerSessions() {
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
                    case 1: startSession(); break;
                    case 2: viewSessionTable(scanner, true); break;
                    case 3: renewSession(); break;
                    case 4: transferSeat(); break;
                    case 5: endSession(); break;
                    case 6: viewSessionTable(scanner, false); break;
                    case 0: return;
                    default: System.out.println("Invalid menu option!");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
                choice = -1;
            }
            if (!dashboard.pause(scanner)) return;
        } while (choice != 0);
    }

    private void startSession() {
        String studentId = readText(scanner, "Student ID: ");
        String normalizedId = Student.normalizeId(studentId);
        
        for (ComputerSession existing : getSessions()) {
            if (!existing.isCompleted() && Student.normalizeId(existing.getStudent().getStudentId()).equals(normalizedId)) {
                throw new IllegalStateException("Student already has an unfinished session.");
            }
        }

        Computer computer;
        while (true) {
            try {
                computer = selectComputer(scanner, computerInventory, "Seat number: ");
                break;
            } catch (IllegalArgumentException e) {
                dashboard.printUI(RED + "Error: " + e.getMessage() + RESET + "\n");
            }
        }

        Student student = getOrCreateStudent(studentId);
        ComputerSession session;
        synchronized (sessionLock) {
            session = new ComputerSession(String.format("SES-%03d", sessions.size() + 1), student, computer, sessionNow());
            sessions.add(session);
        }
        
        dashboard.refreshComputerLayout(computerInventory);
        displaySessionDetails(session, sessionNow(), "Session started successfully.");
    }

    private void renewSession() {
        ComputerSession session = findSessionBySeat(scanner);
        applyAction(session, new SessionRenewal(actionId(), sessionNow()));
        displaySessionDetails(session, sessionNow(), "Session renewed successfully.");
    }

    private void transferSeat() {
        ComputerSession session = findSessionBySeat(scanner);
        Computer newComputer = selectComputer(scanner, computerInventory, "New seat number: ");
        applyAction(session, new SeatTransfer(actionId(), sessionNow(), session.getComputer(), newComputer));
        dashboard.refreshComputerLayout(computerInventory);
        displaySessionDetails(session, sessionNow(), "Seat transferred successfully.");
    }

    private void applyAction(ComputerSession session, SessionAction action) {
        synchronized (sessionLock) {
            session.applyAction(action);
            nextAction++;
        }
    }

    private void endSession() {
        ComputerSession session = findSessionBySeat(scanner);
        synchronized (sessionLock) {
            session.endSession(sessionNow());
            recordSessionPenalty(session);
        }
        
        dashboard.refreshComputerLayout(computerInventory);
        displaySessionDetails(session, sessionNow(), "Session completed successfully.");
    }

    private void renderSessionResult(String text) {
        synchronized (sessionLock) {
            dashboard.clearScreen();
            dashboard.printUI(text + "\n");
        }
    }

    private String actionId() {
        return String.format("ACT-%03d", nextAction);
    }

    private Computer selectComputer(Scanner scanner, ComputerInventory layout, String prompt) {
        Computer computer = layout.getComputerBySeat(readInt(scanner, prompt));
        if (computer == null) {
            throw new IllegalArgumentException("Seat must be from 1 to " + ComputerInventory.TOTAL_COMPUTERS + ".");
        }
        
        return computer;
    }

    private ComputerSession findSessionBySeat(Scanner scanner) {
        int seatNumber = readInt(scanner, "Current seat number: ");
        if (seatNumber < 1 || seatNumber > ComputerInventory.TOTAL_COMPUTERS) {
            throw new IllegalArgumentException("Seat must be from 1 to " + ComputerInventory.TOTAL_COMPUTERS + ".");
        }

        synchronized (sessionLock) {
            for (ComputerSession session : sessions) {
                if (!session.isCompleted() && session.getComputer().getSeatNumber() == seatNumber) {
                    return session;
                }
            }
        }
        throw new IllegalArgumentException("No active session found on seat " + seatNumber + ".");
    }

    private void displaySessionDetails(ComputerSession session, LocalDateTime now, String message) {
        synchronized (sessionLock) {
            String status = session.getStatus(now);
            String[][] details = {
                {"Session ID", session.getSessionId()},
                {"Student ID", session.getStudent().getStudentId()},
                {"Seat Number", String.format(Locale.ENGLISH, "%02d", session.getComputer().getSeatNumber())},
                {"Original Time-In", session.getStartTime().format(FORMAT)},
                {"Current Seat Time-In", session.getCurrentSeatStartTime().format(FORMAT)},
                {"Expected Time-Out", session.getScheduledEndTime().format(FORMAT)},
                {"Status", status},
                {"Actual Time-Out", session.getEndTime() == null ? "-" : session.getEndTime().format(FORMAT)},
                {"Total Usage", session.getElapsedMinutes(now) + " minutes"},
                {"Penalty", "PHP " + session.getPenaltyAmount(now)}
            };

            int labelWidth = 21;
            int valueWidth = 28;

            for (String[] detail : details) {
                valueWidth = Math.max(valueWidth, detail[1].length());
            }

            String rowFormat = "| %-" + labelWidth + "s | %-" + valueWidth + "s |%n";
            String line = "+" + "-".repeat(labelWidth + 2) + "+" + "-".repeat(valueWidth + 2) + "+";
            StringBuilder table = new StringBuilder();
            table.append(GREEN).append(message).append(RESET).append("\n")
                .append(CYAN).append(BOLD)
                .append(dashboard.center("SESSION DETAILS")).append(RESET).append("\n")
                .append(WHITE).append(line).append("\n")
                .append(String.format(Locale.ENGLISH, rowFormat, "Information", "Details"))
                .append(line).append("\n");

            for (String[] detail : details) {
                if (detail[0].equals("Status")) {
                    table.append(String.format(Locale.ENGLISH, "| %-" + labelWidth + "s | ", detail[0])).append(dashboard.formatStatus(status, valueWidth)).append(" |\n");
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
        LocalDateTime timeIn = session.getStartTime();
        LocalDateTime timeOut = session.getEndTime();
        return !timeIn.isBefore(dayStart) && timeIn.isBefore(dayEnd) || timeIn.isBefore(dayStart) && (timeOut == null || timeOut.isAfter(dayStart));
    }

    private void viewSessionTable(Scanner scanner, boolean activeOnly) {
        ArrayList<String> rows = new ArrayList<>();
        String line;
        String header;
        String date;

        synchronized (sessionLock) {
            LocalDateTime now = sessionNow();
            date = now.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH));
            ArrayList<ComputerSession> records = new ArrayList<>();
            int idWidth = 11;
            
            for (ComputerSession session : sessions) {
                if (activeOnly ? session.getEndTime() == null : occurredToday(session, now)) {
                    records.add(session);
                    idWidth = Math.max(idWidth, session.getStudent().getStudentId().length());
                }
            }

            String rowPrefix = "| %-" + idWidth + "s | %4s | %-8s | %-8s | ";
            line = "+" + "-".repeat(idWidth + 2) + "+------+----------+----------+-----------+";
            header = String.format(Locale.ENGLISH, rowPrefix + "%-9s |%n", "Student ID", "Seat", "Time In", "Time Out", "Status");

            for (ComputerSession session : records) {
                LocalDateTime timeOut = session.getEndTime() == null ? session.getScheduledEndTime() : session.getEndTime();
                rows.add(String.format(Locale.ENGLISH, rowPrefix,
                    session.getStudent().getStudentId(),
                    String.format(Locale.ENGLISH, "%02d", session.getComputer().getSeatNumber()),
                    session.getStartTime().format(FORMAT), timeOut.format(FORMAT))
                    + dashboard.formatStatus(session.getStatus(now), 9) + " |\n");
            }
        }

        int pageCount = Math.max(1, (rows.size() + SESSION_ROWS_PER_PAGE - 1) / SESSION_ROWS_PER_PAGE);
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
                table.append(String.format(Locale.ENGLISH, "| %-" + (line.length() - 4) + "s |%n", activeOnly ? "No active sessions found." : "No sessions found for today."));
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
        if (!scanner.hasNextLine()) {
            throw new IllegalStateException("End of input.");
        }
        
        String value = scanner.nextLine().trim();
        
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Input cannot be empty.");
        }
        
        return value;
    }

    private int readInt(Scanner scanner, String prompt) {
        try {
            return Integer.parseInt(readText(scanner, prompt));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid number.");
        }
    }

    public Student getOrCreateStudent(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        return students.computeIfAbsent(Student.normalizeId(studentId), key -> new Student(studentId));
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

    public Transaction recordSessionPenalty(ComputerSession session) {
        if (session.getEndTime() == null) {
            throw new IllegalStateException("End the session before recording a penalty.");
        }
        
        for (Transaction transaction : transactions) {
            if (transaction.containsPenaltyFor(session.getSessionId(), PenaltyReason.OVERTIME)) {
                return transaction;
            }
        }
        
        long amount = session.getPenaltyAmount(session.getEndTime());
        if (amount == 0) return null;
        return createTransaction(session.getStudent(), new Penalty(nextChargeId("PEN"), PenaltyReason.OVERTIME, session.getSessionId(), amount));
    }

    public List<Transaction> getTransactions() {
        return List.copyOf(transactions);
    }

    public List<Transaction> getPendingPenalties(String studentId) {
        String normalizedId = studentId == null ? null : Student.normalizeId(studentId);
        List<Transaction> result = new ArrayList<>();
        
        for (Transaction transaction : transactions) {
            if (transaction.getStatus() != TransactionStatus.PENDING || (normalizedId != null && !Student.normalizeId(transaction.getStudent().getStudentId()).equals(normalizedId))) continue;
            for (Charge charge : transaction.getCharges()) {
                if (charge instanceof Penalty penalty && penalty.getStatus() == PenaltyStatus.UNPAID) {
                    result.add(transaction);
                    break;
                }
            }
        }
        return result;
    }

    public List<Transaction> getPendingPenalties() { 
        return getPendingPenalties(null); 
    }

    public void run() {
        dashboard.initializeScreen(computerInventory);
        Thread clock = dashboard.isLiveTerminal() ? dashboard.startLiveClock(computerInventory) : null;
        
        try {
            while (true) {
                dashboard.displayDashboard(computerInventory);
                dashboard.printUI(CYAN + BOLD + "Select option: " + RESET);
                if (!scanner.hasNextLine()) break;
                int choice = -1;
                boolean needsPause = true;
                try {
                    choice = readInt(scanner, "");
                    dashboard.clearScreen();
                    switch (choice) {
                        case 0: System.out.println("Exiting ERC System..."); return;
                        case 1: computerSessions(); needsPause = false; break;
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
                            if (minutes <= 0) {
                                throw new IllegalArgumentException("Enter positive minutes.");
                            }
                            
                            simulatedMinutes += minutes;
                            dashboard.refreshComputerLayout(computerInventory);
                            System.out.println("Simulated session time: " + sessionNow().format(CLOCK_FORMAT));
                            break;
                        default: System.out.println("Invalid menu option!");
                    }
                } catch (IllegalArgumentException | IllegalStateException e) {
                    System.out.println("Error: " + e.getMessage());
                } finally {
                    if (choice != 0 && needsPause) {
                        dashboard.pause(scanner);
                    }
                    if (choice != 0) {
                        dashboard.restoreDashboard(computerInventory);
                    }
                }
            }
        } finally {
            dashboard.stopLiveClock(clock);
            if (dashboard.isLiveTerminal()) {
                System.out.print(RESET + "\u001B[r\u001B[?6l");
            }
    
            System.out.flush();
        }
    }
}
