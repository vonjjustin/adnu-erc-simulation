package services;

public class ScanningService extends DocumentService {
    public static final double RATE_PER_PAGE = 10.00;

    public ScanningService(String chargeId, int pageCount) {
        this(chargeId, pageCount, java.time.LocalDate.now(java.time.ZoneId.of("Asia/Manila")));
    }

    public ScanningService(String chargeId, int pageCount, java.time.LocalDate serviceDate) {
        super(chargeId, "Scanning Service", pageCount, serviceDate);
    }

    @Override
    public double getRate() {
        return RATE_PER_PAGE;
    }

}