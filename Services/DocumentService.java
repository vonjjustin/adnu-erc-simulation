package services;

import transactions.Charge;
import java.time.LocalDate;

public abstract class DocumentService extends Charge {
    public enum ColorMode { BLACK_AND_WHITE, COLORED }
    public enum CopyPaperSize { SHORT, A4 }
    public static final String BLACK_AND_WHITE = "BLACK_AND_WHITE", COLORED = "COLORED";
    public static final String SHORT = "SHORT", A4 = "A4";

    private final LocalDate serviceDate;
    private final int pageCount;

    public DocumentService(String chargeId, String description, int pageCount, LocalDate serviceDate) {
        super(chargeId, description);
        String error = checkPageCount(pageCount);

        if (!error.isEmpty()) throw new IllegalArgumentException(error);

        this.pageCount = pageCount;
        this.serviceDate = java.util.Objects.requireNonNull(serviceDate);
    }

    public static String checkPageCount(int pageCount) {
        return pageCount <= 0 ? "Page count must be greater than zero." : "";
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public int getPageCount() {
        return pageCount;
    }

    public abstract double getRate();

    @Override
    public final double calculateCost() {
        return getRate() * pageCount;
    }
}