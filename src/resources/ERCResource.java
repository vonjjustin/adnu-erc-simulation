public abstract class ERCResource {
    private String resourceID;      //computer ID
    private ResourceStatus status;  //computer condition
    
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
        status = ResourceStatus.MAINTENANCE;
    }
    
    //to mark resource available
    public void setAvailable() {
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
