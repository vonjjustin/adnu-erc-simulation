package resources;

public class ComputerInventory {
    public static final int TOTAL_COMPUTERS = 32;
    private final Computer[] computers = new Computer[TOTAL_COMPUTERS];

    public ComputerInventory() {
        for (int i = 0; i < computers.length; i++) {
            int seat = i + 1;
            computers[i] = new Computer(String.format("COMP%02d", seat), seat);
        }
    }

    public Computer getComputerBySeat(int seatNumber) {
        return seatNumber >= 1 && seatNumber <= computers.length ? computers[seatNumber - 1] : null;
    }
}