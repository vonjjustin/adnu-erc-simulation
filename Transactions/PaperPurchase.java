/** A charge for buying paper (by sheet or by bundle, depending on the official table). */
package Transactions;


public class PaperPurchase extends Charge {
    public enum PaperSize {
        SHORT("Short (8.5 x 11)", 1.00, 7),
        LONG("Long (8.5 x 13)", 1.50, 6),
        A4("A4", 1.25, 6);

        private final String label;
        private final double pricePerUnit;

        private final int sheetsPerBundle;
        private static final double BUNDLE_PRICE = 5.00;

        PaperSize(String label, double pricePerUnit, int sheetsPerBundle) {
            this.label = label;
            this.pricePerUnit = pricePerUnit;
            this.sheetsPerBundle = sheetsPerBundle;
        }

        public String getLabel() {
            return label;
        }

        public double getPricePerUnit() {
            return pricePerUnit;
        }

        public int getSheetsPerBundle() { return sheetsPerBundle; }

        public double getBundlePrice() { return BUNDLE_PRICE; }

        @Override
        public String toString() {
            return String.format("%s - PHP %.2f each", label, pricePerUnit);
        }
    }

    private final PaperSize paperSize;
    private final int quantity;
    private final boolean byBundle;
 
    public PaperPurchase(String chargeId, PaperSize paperSize, int quantity) {
        this(chargeId, paperSize, quantity, false);
    }

    public PaperPurchase(String chargeId, PaperSize paperSize, int quantity, boolean byBundle) {
        super(chargeId, buildDescription(paperSize, quantity) + (byBundle ? " bundle(s)" : " sheet(s)"));
        this.byBundle = byBundle;
        this.paperSize = paperSize;
        this.quantity = quantity;
    }
     
    private static String buildDescription(PaperSize paperSize, int quantity) {
        if (paperSize == null) {
            throw new IllegalArgumentException("Paper size is required.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be a positive number.");
        }
        return "Paper purchase: " + quantity + " x " + paperSize.getLabel();
    }
 
    public PaperSize getPaperSize() {
        return paperSize;
    }
 
    public int getQuantity() {
        return quantity;
    }
 
    public boolean isByBundle() { return byBundle; }

    @Override
    public double calculateCost() {
        return (byBundle ? paperSize.getBundlePrice() : paperSize.getPricePerUnit()) * quantity;
    }
}