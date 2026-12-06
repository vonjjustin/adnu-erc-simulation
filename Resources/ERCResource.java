package Resources;

public abstract class ERCResource {

    public enum ResourceStatus {
        AVAILABLE,
        IN_USE,
        MAINTENANCE
    }

    private String resourceID;      //computer ID
    private volatile ResourceStatus status;  //computer condition
    
    //constructor
    public ERCResource(String resourceID) {
        this.resourceID = resourceID;
        this.status = ResourceStatus.AVAILABLE;
    }
    
    //to check if the computer is available
    public boolean isAvailable() {
        return status == ResourceStatus.AVAILABLE;
    }
    
    //to mark resource as under maintenance
    public void setMaintenance() {
        if (status == ResourceStatus.IN_USE) throw new IllegalStateException("Resource is currently in use.");
        status = ResourceStatus.MAINTENANCE;
    }
    
    //to mark resource available
    public void setAvailable() {
        if (status == ResourceStatus.IN_USE) throw new IllegalStateException("Resource is currently in use.");
        status = ResourceStatus.AVAILABLE;
    }
    
    //getter for resourceID
    public String getResourceID() {
        return resourceID;
    }
    
    //getter for status
    public ResourceStatus getStatus() {
        return status;
    }
    
    //allow subclasses to update the status of computer
    protected void updateStatus(ResourceStatus status) {
        this.status = status;
    }
    
    //abstract method to determine if computer or printer
    public abstract String getResourceType();
}