/** A charge for buying paper (by sheet or by bundle, depending on the official table). */
package moodules.transactions.classes;

import modules.transactions.enums.*;

public class PaperPurchase extends Charge {
    private final PaperSize paperSize;
    private final int quantity;
 
    public PaperPurchase(String chargeId, PaperSize paperSize, int quantity) {
        super(chargeId, buildDescription(paperSize, quantity));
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
 
    @Override
    public double calculateCost() {
        return paperSize.getPricePerUnit() * quantity;
    }
}