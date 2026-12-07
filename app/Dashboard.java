package app;

import resources.ComputerInventory;
import sessions.ComputerSession;
import java.util.Locale;
import java.util.List;
import java.util.Scanner;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class Dashboard {
    static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy | hh:mm:ss a", Locale.ENGLISH);

    private static final DateTimeFormatter SHORT_CLOCK_FORMAT = DateTimeFormatter.ofPattern("EEE, MMM dd, yyyy | hh:mm:ss a", Locale.ENGLISH);
    private static final DateTimeFormatter ACTUAL_CLOCK_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy | hh:mm:ss a", Locale.ENGLISH);
    static final ZoneId PH_ZONE = ZoneId.of("Asia/Manila");
    static final int CLOCK_ROW = 4;
    static final int SEAT_TITLE_ROW = 9;
    static final int SEAT_ROW = 11;
    static final int SIMULATION_ROW = 8;
    static final int CONTENT_ROW = 22;
    static final int SCREEN_WIDTH = 56;

    static final String CYAN = "\u001B[96m";
    static final String GREEN = "\u001B[92m";
    static final String RED = "\u001B[91m";
    static final String YELLOW = "\u001B[93m";
    static final String MAGENTA = "\u001B[95m";
    static final String WHITE = "\u001B[97m";
    static final String BOLD = "\u001B[1m";
    static final String RESET = "\u001B[0m";
    private final ERCSystem system;
    private final boolean liveTerminal;
    private boolean resultScreen;

    public Dashboard(ERCSystem system, String[] args) {
        this.system = system;
        this.liveTerminal = canUseLiveTerminal(args);
    }

    public boolean isLiveTerminal() { return liveTerminal; }

    private static String plainText(String text) {
        return text.replaceAll("\\u001B\\[[0-9;]*m", "");
    }

    void printUI(String text) {
        synchronized (system.sessionLock()) {
            System.out.print(liveTerminal ? text : plainText(text));
            System.out.flush();
        }
    }

    private static boolean canUseLiveTerminal(String[] args) {
        for (String arg : args) {
            if ("--plain".equals(arg)) return false;
            if ("--live".equals(arg)) return true;
        }
        return true;
    }

    String clockLine() {
        LocalDateTime now = system.sessionNow();
        boolean open = system.isOpen(now);
        String date = now.format(CLOCK_FORMAT);
        String status = open ? "OPEN" : "CLOSED";
        
        if (system.isSimulated() || date.length() + status.length() + 6 > SCREEN_WIDTH) {
            date = now.format(SHORT_CLOCK_FORMAT);
        }
        return WHITE + (system.isSimulated() ? " SIM | " : " | ") + date + " | " + (open ? GREEN : RED) + BOLD + status + RESET;
    }

    String simulationLine() {
        LocalDateTime now = system.philippinesNow();
        return " ACTUAL CLOCK: " + now.format(ACTUAL_CLOCK_FORMAT);
    }

    String statusLine() {
        String plainText = "| Available | Occupied | Maintenance | Overdue |";

        int padding = Math.max(0, (SCREEN_WIDTH - plainText.length()) / 2);

        return " ".repeat(padding)
            + WHITE + "| "
            + GREEN + BOLD + "Available" + RESET
            + WHITE + " | "
            + RED + BOLD + "Occupied" + RESET
            + WHITE + " | "
            + YELLOW + BOLD + "Maintenance" + RESET
            + WHITE + " | "
            + MAGENTA + BOLD + "Overdue" + RESET
            + WHITE + " |" + RESET;
    }

    String dividerLine() {
        return WHITE + "=".repeat(SCREEN_WIDTH) + RESET;
    }

    Thread startLiveClock(ComputerInventory computerInventory) {
        Thread clockThread = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    synchronized (system.sessionLock()) {
                        if (!resultScreen) {
                            StringBuilder update = new StringBuilder("\u001B[s");
                            appendRow(update, CLOCK_ROW, clockLine());
                            appendRow(update, SIMULATION_ROW, !system.isSimulated() ? "" : simulationLine());
                            appendComputerRows(update, computerInventory);
                            System.out.print(update.append("\u001B[u").toString());
                            System.out.flush();
                        }
                    }
                    Thread.sleep(1000);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "ERC-live-clock");
        clockThread.setDaemon(true);
        clockThread.start();
        return clockThread;
    }

    void stopLiveClock(Thread clockThread) {
        if (clockThread == null) return;
        clockThread.interrupt();
        try {
            clockThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    void initializeScreen(ComputerInventory computerInventory) {
        if (!liveTerminal) return;
        StringBuilder screen = new StringBuilder("\u001B[r\u001B[?6l\u001B[2J\u001B[H");
        appendRow(screen, 1, CYAN + BOLD + "=".repeat(SCREEN_WIDTH) + RESET);
        appendRow(screen, 2, CYAN + BOLD + "            ADNU | ELECTRONIC RESOURCES CENTER" + RESET);
        appendRow(screen, 3, CYAN + BOLD + "=".repeat(SCREEN_WIDTH) + RESET);
        appendRow(screen, CLOCK_ROW, clockLine());
        appendRow(screen, 5, dividerLine());
        appendRow(screen, 6, statusLine());
        appendRow(screen, 7, dividerLine());
        appendRow(screen, SEAT_TITLE_ROW, CYAN + BOLD + center("COMPUTER SEATS") + RESET);
        appendComputerRows(screen, computerInventory);
        appendRow(screen, SIMULATION_ROW, !system.isSimulated() ? "" : simulationLine());
        appendRow(screen, CONTENT_ROW - 1, dividerLine());

        System.out.print(screen.toString());
        clearScreen();
    }

    void clearScreen() {
        synchronized (system.sessionLock()) {
            if (liveTerminal) System.out.print(resultScreen ? "\u001B[2J\u001B[H" : "\u001B[" + CONTENT_ROW + ";1H\u001B[J");
            System.out.flush();
        }
    }

    void openResultScreen() {
        synchronized (system.sessionLock()) {
            resultScreen = true;
            if (liveTerminal) System.out.print(RESET + "\u001B[r\u001B[?6l\u001B[2J\u001B[H");
            else System.out.println();
            System.out.flush();
        }
    }

    void restoreDashboard(ComputerInventory computerInventory) {
        synchronized (system.sessionLock()) {
            if (resultScreen) {
                resultScreen = false;
                initializeScreen(computerInventory);
            }
        }
    }

    private static void appendRow(StringBuilder output, int row, String text) {
        output.append("\u001B[").append(row).append(";1H\u001B[2K").append(text);
    }


    private static final int[][] SEAT_LAYOUT = {
        {1, 2, 3, 4, 0, 5, 6, 7, 8},
        {9, 10, 11, 12, 0, 13, 14, 15, 16},
        {17, 18, 19, 20, 0, 21, 22, 23, 24},
        {25, 26, 27, 28, 0, 0, 0, 0, 0},
        {29, 30, 31, 32, 0, 0, 0, 0, 0}
    };

    private static boolean[] overdueSeats(List<ComputerSession> sessions, LocalDateTime now) {
        boolean[] overdue = new boolean[ComputerInventory.TOTAL_COMPUTERS + 1];
        for (ComputerSession session : sessions) {
            if (!session.isCompleted() && session.isOverdue(now)) {
                overdue[session.getComputer().getSeatNumber()] = true;
            }
        }
        return overdue;
    }

    private static String[] liveRows(ComputerInventory layout, List<ComputerSession> sessions, LocalDateTime now) {
        boolean[] overdue = overdueSeats(sessions, now);
        String[] rows = new String[SEAT_LAYOUT.length];
        for (int r = 0; r < SEAT_LAYOUT.length; r++) {
            StringBuilder line = new StringBuilder("      ");
            for (int seat : SEAT_LAYOUT[r]) {
                if (seat == 0) {
                    line.append("     ");
                    continue;
                }
                String color = overdue[seat] ? MAGENTA : switch (layout.getComputerBySeat(seat).getStatus()) {
                    case AVAILABLE -> GREEN;
                    case IN_USE -> RED;
                    case MAINTENANCE -> YELLOW;
                };
                line.append("[").append(BOLD).append(color).append(String.format(Locale.ENGLISH, "%02d", seat)).append(RESET).append("] ");
            }
            rows[r] = line.toString().replace("]      [", "]            [")
                .replace("] [", "][").stripTrailing()
                .replace("[" + BOLD, WHITE + "[" + BOLD)
                .replace(RESET + "]", RESET + WHITE + "]" + RESET);
        }
        return rows;
    }

    private static String plainRows(ComputerInventory layout, List<ComputerSession> sessions, LocalDateTime now) {
        boolean[] overdue = overdueSeats(sessions, now);
        StringBuilder rows = new StringBuilder();
        for (int seat = 1; seat <= ComputerInventory.TOTAL_COMPUTERS; seat++) {
            String mark = overdue[seat] ? "D" : switch (layout.getComputerBySeat(seat).getStatus()) {
                case AVAILABLE -> "A";
                case IN_USE -> "O";
                case MAINTENANCE -> "M";
            };
            rows.append(String.format(Locale.ENGLISH, "[%02d:%s] ", seat, mark));
            if (seat % 8 == 0) rows.append("\n");
        }
        return rows.toString();
    }

    private void appendComputerRows(StringBuilder output, ComputerInventory computerInventory) {
        String[] rows = liveRows(computerInventory, system.getSessions(), system.sessionNow());

        for (int i = 0; i < rows.length; i++){
            appendRow(output, SEAT_ROW + 2 * i, rows[i]);
        }
    }

    void refreshComputerLayout(ComputerInventory computerInventory) {
        if (!liveTerminal) return;
        synchronized (system.sessionLock()) {
            if (resultScreen) return;
            StringBuilder update = new StringBuilder("\u001B[s");
            appendComputerRows(update, computerInventory);
            appendRow(update, SIMULATION_ROW,!system.isSimulated() ? "" : simulationLine());
            System.out.print(update.append("\u001B[u").toString());
            System.out.flush();
        }
    }

    boolean pause(Scanner scanner) {
        System.out.print(resultScreen ? "Press ENTER to continue..." : "\nPress ENTER to continue...");
        System.out.flush();
        if (!scanner.hasNextLine()) return false;
        scanner.nextLine();
        return true;
    }

    String center(String text) {
        return " ".repeat(Math.max(0, (SCREEN_WIDTH - text.length()) / 2)) + text;
    }

    private static String menuPair(String left, String right) {
        return String.format(Locale.ENGLISH, "%-33s%s", left, right);
    }

    void displayDashboard(ComputerInventory computerInventory) {
        clearScreen();
        refreshComputerLayout(computerInventory);
        if (!liveTerminal) {
            printUI("\n" + dividerLine() + "\n" + center("ADNU | ELECTRONIC RESOURCES CENTER") + "\n" + dividerLine() + "\n" + clockLine() + "\n");
            if (system.isSimulated()) printUI(simulationLine() + "\n");

            printUI(statusLine() + "\n" + center("COMPUTER SEATS") + "\n");
            printUI(plainRows(computerInventory, system.getSessions(), system.sessionNow()) + "A=Available O=Occupied M=Maintenance D=Overdue\n");
        }

        String line = dividerLine();

        printUI(
            CYAN + BOLD + center("MAIN MENU") + RESET + "\n"
            + line + "\n"
            + CYAN + BOLD + menuPair("[1] Computer Sessions", "[2] Document Services") + RESET + "\n"
            + line + "\n"
            + WHITE + menuPair("[3] Penalty Settlement", "[4] Resource Management") + "\n"
            + menuPair("[5] System Reports", "[0] Exit System") + "\n"
            + "[6] Advance Clock" + RESET + "\n"
            + line + "\n"
        );

        System.out.flush();
    }

    String formatStatus(String status, int width) {
        String color;
        switch (status) {
            case "ACTIVE":
                color = GREEN;
                break;
            case "OVERDUE":
                color = MAGENTA;
                break;
            case "COMPLETED":
                color = CYAN;
                break;
            default:
                color = WHITE;
        }
        return color + String.format(Locale.ENGLISH, "%-" + width + "s", status) + RESET + WHITE;
    }
}