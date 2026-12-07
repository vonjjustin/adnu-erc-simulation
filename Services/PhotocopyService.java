package services;

public class PhotocopyService extends DocumentService {
    private static final double BLACK_AND_WHITE_RATE = 3.00, COLORED_RATE = 10.00;
    private final ColorMode photocopyType;
    private final CopyPaperSize paperSize;

    public PhotocopyService(String chargeId, String photocopyType, String paperSize, int pageCount) {
        this(chargeId, photocopyType, paperSize, pageCount, java.time.LocalDate.now(java.time.ZoneId.of("Asia/Manila")));
    }

    public PhotocopyService(String chargeId, String photocopyType, String paperSize, int pageCount, java.time.LocalDate serviceDate) {
        super(chargeId, "Photocopy Service", pageCount, serviceDate);
        rateFor(photocopyType);

        if (!SHORT.equals(paperSize) && !A4.equals(paperSize)) {
            throw new IllegalArgumentException("Photocopy paper size must be SHORT or A4.");
        }

        this.photocopyType = ColorMode.valueOf(photocopyType);
        this.paperSize = CopyPaperSize.valueOf(paperSize);
    }

    public String getPhotocopyType() { 
        return photocopyType.name();
    }

    public String getPaperSize() { 
        return paperSize.name(); 
    }

    public static double rateFor(String type) {
        if (BLACK_AND_WHITE.equals(type)) return BLACK_AND_WHITE_RATE;
        if (COLORED.equals(type)) return COLORED_RATE;

        throw new IllegalArgumentException("Photocopy type must be BLACK_AND_WHITE or COLORED.");
    }

    @Override
    public double getRate() { return rateFor(photocopyType.name()); }
}