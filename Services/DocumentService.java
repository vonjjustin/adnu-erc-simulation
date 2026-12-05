package Services;

import Transactions.Charge;

import java.time.LocalDate;

public abstract class DocumentService extends Charge {

    public static final String BLACK_AND_WHITE = "BLACK_AND_WHITE", COLORED = "COLORED";
    public static final String SHORT = "SHORT", A4 = "A4"; 

    private LocalDate serviceDate;
    private int pageCount;

    public DocumentService(String chargeId, String description, int pageCount) {
        super(chargeId, description);

        if (pageCount <= 0) {
            System.out.println("Page count must be greater than zero.");
            this.pageCount = 0;
        } else {
            this.pageCount = pageCount;
        }

        this.serviceDate = LocalDate.now();
    }

    public static String checkPageCount(int pageCount) {
        if (pageCount <= 0) {
            return "Page count must be greater than zero.";
        }

        return "";
    }

    // Use the same simulated date as the dashboard for service receipts.
    public void useServiceDate(LocalDate date) {
        this.serviceDate = date;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public int getPageCount() {
        return pageCount;
    }

    public int getQuantity() {
        return pageCount;
    }

    public void setPageCount(int pageCount) {
        String error = checkPageCount(pageCount);

        if (!error.isEmpty()) {
            System.out.println(error);
        } else {
            this.pageCount = pageCount;
        }
    }

    @Override
    public abstract double calculateCost();
}