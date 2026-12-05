package Resources;


public class ComputerLayout {
    // Store 32 computer objects
    private Computer[] computers;

    // ANSI color codes
    private static final String CYAN = "\u001B[96m";
    private static final String GREEN = "\u001B[92m";
    private static final String RED = "\u001B[91m";
    private static final String YELLOW = "\u001B[93m";
    private static final String WHITE = "\u001B[97m";
    private static final String BOLD = "\u001B[1m";
    private static final String RESET = "\u001B[0m";

    // 0 represents an empty space or aisle
    private int[][] seatLayout = {
        {1, 2, 3, 4, 0, 5, 6, 7, 8},
        {9, 10, 11, 12, 0, 13, 14, 15, 16},
        {17, 18, 19, 20, 0, 21, 22, 23, 24},
        {25, 26, 27, 28, 0, 0, 0, 0, 0},
        {29, 30, 31, 32, 0, 0, 0, 0, 0}
    };

    // Constructor
    public ComputerLayout() {
        computers = new Computer[32];

        // Create 32 computer objects
        for (int i = 0; i < computers.length; i++) {

            String compID = String.format("COMP%02d", i + 1);

            computers[i] = new Computer(compID, i + 1);
        }
    }

    // Retrieve a computer using its seat number
    public Computer getCompSeat(int seatNumber) {

        if (seatNumber < 1 || seatNumber > computers.length) {
            return null;
        }

        return computers[seatNumber - 1];
    }

    // Display the computer layout
    public void displayLayout() {

        System.out.println();

        System.out.println(CYAN + BOLD
            + "                    COMPUTER SEATS" + RESET);

        System.out.println();

        for (String row : getPinnedLayoutRows()) {

            // Remove unwanted spacing between adjacent seats
            // and preserve the center aisle
            String spaced = row
                .replace("]      [", "]            [")
                .replace("] [", "][")
                .stripTrailing();

            // Keep brackets white
            spaced = spaced
                .replace("[" + BOLD, WHITE + "[" + BOLD)
                .replace(RESET + "]", RESET + WHITE + "]" + RESET);

            System.out.println(spaced);
            System.out.println();
        }
    }

    // Generate five rows for the fixed dashboard
    public String[] getPinnedLayoutRows() {

        String[] rows = new String[seatLayout.length];

        for (int row = 0; row < seatLayout.length; row++) {

            StringBuilder line = new StringBuilder("      ");

            for (int seat : seatLayout[row]) {

                // Display empty space or aisle
                if (seat == 0) {
                    line.append("     ");
                    continue;
                }

                Computer computer = getCompSeat(seat);

                String color;

                // Determine the computer's status color
                switch (computer.getStatus()) {

                    case AVAILABLE:
                        color = GREEN;
                        break;

                    case IN_USE:
                        color = RED;
                        break;

                    case MAINTENANCE:
                        color = YELLOW;
                        break;

                    default:
                        color = RESET;
                }

                // Construct the computer seat display
                line.append("[")
                    .append(BOLD)
                    .append(color)
                    .append(String.format("%02d", seat))
                    .append(RESET)
                    .append("] ");
            }

            rows[row] = line.toString();
        }

        return rows;
    }
}