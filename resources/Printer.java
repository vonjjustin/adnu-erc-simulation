package resources;

public class Printer extends ERCResource {
    public Printer(String resourceId) {
        super(resourceId);
    }

    public boolean startPrint() { 
        return acquire(); 
    }

    public void finishPrint() { 
        release(); 
    }

    @Override
    public String getResourceType() {
        return "Printer";
    }
}