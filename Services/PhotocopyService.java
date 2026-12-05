package Services;

public class PhotocopyService extends DocumentService {

    private static final double BW_RATE = 3.00, COLORED_RATE = 10.00;

    private String photocopyType;
    private String paperSize;

    public PhotocopyService(String chargeId, String photocopyType, String paperSize, int pageCount) {
        super(chargeId, "Photocopy Service", pageCount);

        this.photocopyType = BLACK_AND_WHITE;
        this.paperSize = DocumentService.SHORT;

        String error = setCopyOptions(photocopyType, paperSize);

        if (!error.isEmpty()) {
            System.out.println(error);
        }
    }

    private String validateOptions(String type, String size) {

        if (!BLACK_AND_WHITE.equals(type) && !COLORED.equals(type)) {
            return "Photocopy type must be BLACK_AND_WHITE or COLORED.";
        }

        if (!DocumentService.SHORT.equals(size) && !DocumentService.A4.equals(size)) {
            return "Photocopy paper size must be SHORT or A4.";
        }

        return "";
    }

    public String getPhotocopyType() {
        return photocopyType;
    }

    public String getPaperSize() {
        return paperSize;
    }

    public final String setCopyOptions(String type, String size) {

        String error = validateOptions(type, size);

        if (!error.isEmpty()) {
            return error;
        }

        this.photocopyType = type;
        this.paperSize = size;

        return "";
    }

    public double getRate() {
        if (BLACK_AND_WHITE.equals(photocopyType)) {
            return BW_RATE;
        }

        return COLORED_RATE;
    }

    @Override
    public double calculateCost() {
        return getRate() * getQuantity();
    }
}