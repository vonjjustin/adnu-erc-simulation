package Transactions;

/** A charge for buying paper by bundle only. */
public class PaperPurchase extends Charge {

    public enum PaperSize {
        SHORT("Short (8.5 x 11)", 7),
        LONG("Long (8.5 x 13)", 6),
        A4("A4", 6);

        private final String label;
        private final int sheetsPerBundle;

        private static final double BUNDLE_PRICE = 5.00;

        PaperSize(String label, int sheetsPerBundle) {
            this.label = label;
            this.sheetsPerBundle = sheetsPerBundle;
        }

        public String getLabel() {
            return label;
        }

        public int getSheetsPerBundle() {
            return sheetsPerBundle;
        }

        public double getBundlePrice() {
            return BUNDLE_PRICE;
        }

        @Override
        public String toString() {
            return String.format(
                "%s - PHP %.2f per bundle",
                label, BUNDLE_PRICE
            );
        }
    }

    private final PaperSize paperSize;
    private final int quantity;

    public PaperPurchase(String chargeId,
                         PaperSize paperSize,
                         int quantity) {

        super(chargeId,
            buildDescription(paperSize, quantity)
                + " bundle(s)");

        this.paperSize = paperSize;
        this.quantity = quantity;
    }

    private static String buildDescription(
            PaperSize paperSize, int quantity) {

        if (paperSize == null) {
            throw new IllegalArgumentException(
                "Paper size is required."
            );
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                "Quantity must be a positive number."
            );
        }

        return "Paper purchase: " + quantity
            + " x " + paperSize.getLabel();
    }

    public PaperSize getPaperSize() {
        return paperSize;
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public double calculateCost() {
        return paperSize.getBundlePrice() * quantity;
    }
}