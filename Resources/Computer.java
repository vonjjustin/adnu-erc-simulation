package Resources;

public class Computer extends ERCResource {
    private int seatNumber;
    
    //constructor
    public Computer(String resourceID, int seatNumber) {
        super(resourceID);  //from ERCResource abstract class
        this.seatNumber = seatNumber;
    }
    
    public boolean occupyComputer() {
        //checks if the computer is available
        if (!isAvailable()) {
            return false;
        }
        
        //to update computer as IN_USE
        updateStatus(ResourceStatus.IN_USE);
        return true;
    }
    
    public void releaseComputer() {
        if (getStatus() == ResourceStatus.IN_USE) {
            updateStatus(ResourceStatus.AVAILABLE);
        }
    }
    
    public int getSeatNumber() {
        return seatNumber;
    }
    
    @Override
    public String getResourceType() {
        return "Computer";
    }
}