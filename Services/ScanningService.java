package Services;

public class ScanningService extends DocumentService {

    private static final double RATE_PER_PAGE = 10.00;

    public ScanningService(String chargeId, int pageCount) {
        super(chargeId, "Scanning Service", pageCount);
    }

    public double getRate() {
        return RATE_PER_PAGE;
    }

    @Override
    public double calculateCost() {
        return getRate() * getQuantity();
    }
}