package Resources;

public class Printer extends ERCResource {
    //constructor
    public Printer(String resourceID) {
        super(resourceID);
    }
    
    //default printer being used
    public boolean startPrint(int choice) {
        if (!isAvailable()) {
            return false;
        }
        
        updateStatus(ResourceStatus.IN_USE);
        return true;
    }
    
    //To mark printer as available after service
    public void finishPrint() {
        if (getStatus() == ResourceStatus.IN_USE) {
            updateStatus(ResourceStatus.AVAILABLE);
        }
    }
    
    @Override
    public String getResourceType() {
        return "Printer";
    }
}