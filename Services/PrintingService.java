package Services;

public class PrintingService extends DocumentService {

    public static final String NONE = "NONE", MINIMUM = "MINIMUM", HALF = "HALF", FULL = "FULL";
    private static final double BW_RATE = 2.00, COLORED_MINIMUM_RATE = 3.00, COLORED_HALF_RATE = 6.00, COLORED_FULL_RATE = 10.00;

    private String printType;
    private String printCoverage;

    public PrintingService(String chargeId, String printType, String printCoverage, int pageCount) {
        super(chargeId, "Printing", pageCount);

        this.printType = BLACK_AND_WHITE;
        this.printCoverage = NONE;

        String error = setPrintOptions(printType, printCoverage);

        if (!error.isEmpty()) {
            System.out.println(error);
        }
    }

    public final String setPrintOptions(String printType, String printCoverage) {

        if (BLACK_AND_WHITE.equals(printType)) {
            this.printType = printType;
            this.printCoverage = NONE;
            return "";
        }

        if (COLORED.equals(printType)) {
            if (MINIMUM.equals(printCoverage) || HALF.equals(printCoverage) || FULL.equals(printCoverage)) {

                this.printType = printType;
                this.printCoverage = printCoverage;
                return "";
            }

            return "Colored printing needs MINIMUM, HALF, or FULL.";
        }

        return "Printing type must be BLACK_AND_WHITE or COLORED.";
    }

    public String getPrintType() {
        return printType;
    }

    public String getPrintCoverage() {
        return printCoverage;
    }

    public double getRate() {
        if (BLACK_AND_WHITE.equals(printType)) {
            return BW_RATE;
        } 
        else if (MINIMUM.equals(printCoverage)) {
            return COLORED_MINIMUM_RATE;
        } 
        else if (HALF.equals(printCoverage)) {
            return COLORED_HALF_RATE;
        } 
        else {
            return COLORED_FULL_RATE;
        }
    }

    @Override
    public double calculateCost() {
        return getRate() * getQuantity();
    }
}