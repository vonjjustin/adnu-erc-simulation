import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

public class Dashboard {
    private ComputerLayout computerLayout;

    // ANSI color codes
    private static final String CYAN = "\u001B[96m";
    private static final String GREEN = "\u001B[92m";
    private static final String RED = "\u001B[91m";
    private static final String YELLOW = "\u001B[93m";
    private static final String MAGENTA = "\u001B[95m";
    private static final String WHITE = "\u001B[97m";
    public static final String BLUE = "\u001B[34m";
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    
    
    private static final int CLOCK_ROW = 4;
    private static final int SCREEN_WIDTH = 56;

    //constructor
    public Dashboard(ComputerLayout computerLayout) {
        this.computerLayout = computerLayout;
    }
    
    private void displayLiveClock() throws InterruptedException {
        DateTimeFormatter format =
            DateTimeFormatter.ofPattern("| EEEE, MMMM dd, yyyy | hh:mm:ss a");
            
        String line = WHITE + "=".repeat(SCREEN_WIDTH) + RESET;
        
        while (!Thread.currentThread().isInterrupted()) {
    
            ZonedDateTime currentTime =
                ZonedDateTime.now(ZoneId.of("Asia/Manila"));
    
            String timeLine =
                " " + currentTime.format(format)
                + " | " + GREEN + BOLD + "OPEN" + RESET;
    
            String statusLine =
                "  | " + GREEN + BOLD + "Available" + RESET
                + " | " + RED + BOLD + "Occupied" + RESET
                + " | " + YELLOW + BOLD + "Maintenance" + RESET
                + " | " + MAGENTA + BOLD + "Overdue" + RESET + " |";
    
            System.out.print("\u001B[s");
    
            System.out.print("\u001B[" + CLOCK_ROW + ";1H");
            System.out.print("\u001B[2K");
            System.out.print(timeLine);
    
            // Row 5: Line below time
            System.out.print("\u001B[" + (CLOCK_ROW + 1) + ";1H");
            System.out.print("\u001B[2K");
            System.out.print(line);
    
            // Row 6: Status legend
            System.out.print("\u001B[" + (CLOCK_ROW + 2) + ";1H");
            System.out.print("\u001B[2K");
            System.out.print(statusLine);
    
            // Row 7: Line below status legend
            System.out.print("\u001B[" + (CLOCK_ROW + 3) + ";1H");
            System.out.print("\u001B[2K");
            System.out.print(line);
    
            System.out.flush();
    
            System.out.print("\u001B[u");
            System.out.flush();
    
            Thread.sleep(1000);
    }
}

    public void startLiveClock() {
    
        Thread clockThread = new Thread(() -> {
    
            try {
                displayLiveClock();
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
    
        });
    
        clockThread.setDaemon(true);
        clockThread.start();
    }

    public void displayDashboard() {
        
        // Clear terminal screen
        System.out.print("\u001B[2J\u001B[H");
        
        System.out.println(CYAN + BOLD + "========================================================");
        System.out.println("            ADNU | ELECTRONIC RESOURCES CENTER");
        System.out.println("========================================================" + RESET);

        // Reserved row for live clock
        System.out.println(" ");

        // COMPUTER LAYOUT
        System.out.println("\n\n");
        computerLayout.displayLayout();

        // MAIN MENU
        displayMenu();

        // Start clock AFTER dashboard is displayed
        startLiveClock();
    }
    
    public void displayMenu() {
        System.out.println("========================================================");
        System.out.println(CYAN + BOLD + "                      MAIN MENU" + RESET);

        System.out.println("========================================================");
    
        // First row
        System.out.printf(
            "%-32s %-32s%n",
            CYAN + BOLD +  "[1] Computer Sessions" + RESET,
            CYAN + BOLD + "           [2] Document Services" + RESET
        );
    
        System.out.println("========================================================"); 
        
        // Second row
        System.out.printf(
            "%-32s %-32s%n",
            "[3] Penalty Settlement",
            "[4] Resource Management"
        );
    
        // Third row
        System.out.printf(
            "%-32s %-32s%n",
            "[5] System Reports",
            "[0] Exit System"
        );
    
        // Separate simulated clock option
        System.out.printf(
            "%-32s%n",
            "[6] Advance Clock"
        );
    
        System.out.println(
            "========================================================");
    }
    
    public int getMenuChoice(Scanner scanner) {

        System.out.print(CYAN + BOLD + "Select option: " + RESET);

        if (scanner.hasNextInt()) {
            return scanner.nextInt();
        }

        scanner.nextLine();

        System.out.println(RED + "Invalid input! Please enter a number." + RESET);

        return -1;
    }
}
