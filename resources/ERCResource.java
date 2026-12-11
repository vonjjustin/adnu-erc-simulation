package resources;

public abstract class ERCResource {

    public enum ResourceStatus {
        AVAILABLE,
        IN_USE,
        MAINTENANCE
    }

    private final String resourceId;
    private volatile ResourceStatus status;

    public ERCResource(String resourceId) {
        if (resourceId == null || resourceId.isBlank() || resourceId.length() > 64 || resourceId.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid resource ID.");
        }
        this.resourceId = resourceId.trim();
        this.status = ResourceStatus.AVAILABLE;
    }

    public boolean isAvailable() {
        return status == ResourceStatus.AVAILABLE;
    }

    public synchronized void setMaintenance() {
        if (status == ResourceStatus.IN_USE) throw new IllegalStateException("Resource is currently in use.");
        status = ResourceStatus.MAINTENANCE;
    }

    public synchronized void setAvailable() {
        if (status == ResourceStatus.IN_USE) throw new IllegalStateException("Resource is currently in use.");
        status = ResourceStatus.AVAILABLE;
    }

    public String getResourceId() {
        return resourceId;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    protected synchronized boolean acquire() {
        if (!isAvailable()) return false;
        status = ResourceStatus.IN_USE;
        return true;
    }

    protected synchronized void release() {
        if (status == ResourceStatus.IN_USE) {
            status = ResourceStatus.AVAILABLE;
        }
    }

    public abstract String getResourceType();
}