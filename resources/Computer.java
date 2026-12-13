package resources;

public class Computer extends ERCResource {
    private final int seatNumber;
    private Object sessionOwner;

    public Computer(String resourceId, int seatNumber) {
        super(resourceId);
        if (seatNumber < 1 || seatNumber > ComputerInventory.TOTAL_COMPUTERS) {
            throw new IllegalArgumentException("Invalid seat number.");
        }
        
        this.seatNumber = seatNumber;
    }

    public boolean occupyComputer() { 
        return acquire(); 
    }

    public synchronized void releaseComputer() {
        if (sessionOwner != null) {
            throw new IllegalStateException("End the owning session first.");
        }
        
        release();
    }

    public synchronized boolean occupyForSession(Object owner) {
        java.util.Objects.requireNonNull(owner);
        if (!acquire()) {
            return false;
        }
        
        sessionOwner = owner;
        return true;
    }

    public synchronized void releaseForSession(Object owner) {
        if (owner == null || owner != sessionOwner) {
            throw new IllegalStateException("Not the owning session.");
        }

        sessionOwner = null;
        release();
    }

    public int getSeatNumber() {
        return seatNumber;
    }

    @Override
    public String getResourceType() {
        return "Computer";
    }
}
