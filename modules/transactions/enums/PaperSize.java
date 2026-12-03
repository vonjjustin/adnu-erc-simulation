package modules.transactions.enums;

public enum PaperSize {
    SHORT("Short (8.5 x 11)", 1.00),
    LONG("Long (8.5 x 13)", 1.50),
    A4("A4", 1.25);

    private final String label;
    private final double pricePerUnit;

    PaperSize(String label, double pricePerUnit) {
        this.label = label;
        this.pricePerUnit = pricePerUnit;
    }

    public String getLabel() {
        return label;
    }

    public double getPricePerUnit() {
        return pricePerUnit;
    }

    @Override
    public String toString() {
        return String.format("%s - PHP %.2f each", label, pricePerUnit);
    }
}