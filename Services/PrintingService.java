package services;

public class PrintingService extends DocumentService {
    public enum ColorCoverage { NONE, MINIMUM, HALF, FULL }
    public static final String NONE = "NONE", MINIMUM = "MINIMUM", HALF = "HALF", FULL = "FULL";
    private static final double BLACK_AND_WHITE_RATE = 2.00, COLORED_MINIMUM_RATE = 3.00, COLORED_HALF_RATE = 6.00, COLORED_FULL_RATE = 10.00;
    private final ColorMode printingType;
    private final ColorCoverage colorCoverage;

    public PrintingService(String chargeId, String printingType, String colorCoverage, int pageCount) {
        this(chargeId, printingType, colorCoverage, pageCount, java.time.LocalDate.now(java.time.ZoneId.of("Asia/Manila")));
    }

    public PrintingService(String chargeId, String printingType, String colorCoverage, int pageCount, java.time.LocalDate serviceDate) {
        super(chargeId, "Printing", pageCount, serviceDate);
        String coverage = BLACK_AND_WHITE.equals(printingType) ? NONE : colorCoverage;
        rateFor(printingType, coverage);

        this.printingType = ColorMode.valueOf(printingType);
        this.colorCoverage = ColorCoverage.valueOf(coverage);
    }

    public String getPrintingType() { 
        return printingType.name(); 
    }

    public String getColorCoverage() { 
        return colorCoverage.name(); 
    }

    public static double rateFor(String type, String coverage) {
        if (BLACK_AND_WHITE.equals(type)) return BLACK_AND_WHITE_RATE;
        if (!COLORED.equals(type)) throw new IllegalArgumentException("Printing type must be BLACK_AND_WHITE or COLORED.");
        if (MINIMUM.equals(coverage)) return COLORED_MINIMUM_RATE;
        if (HALF.equals(coverage)) return COLORED_HALF_RATE;
        if (FULL.equals(coverage)) return COLORED_FULL_RATE;

        throw new IllegalArgumentException("Colored printing needs MINIMUM, HALF, or FULL.");
    }

    @Override
    public double getRate() { return rateFor(printingType.name(), colorCoverage.name()); }
}