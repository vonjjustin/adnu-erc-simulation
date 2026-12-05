package Transactions;

import java.util.ArrayList;
import java.util.List;
import Resources.Student;
import Transactions.Penalty.PenaltyReason;
import Transactions.Penalty.PenaltyStatus;

public class Transaction{
    public enum TransactionStatus {
        PENDING,
        PAID,
        CANCELLED
    }

    private final String transactionId;
    private final Student student;
    private final ArrayList<Charge> charges = new ArrayList<>();
    private TransactionStatus status;
    private double totalPaid;
    private double amountTendered;
    private double change;

    public Transaction(String transactionId, Student student) { //constructor
        if (transactionId == null || transactionId.trim().isEmpty()) { //validates the transaction by its ID and student
            throw new IllegalArgumentException("Transaction ID is required.");
        }
        if (student == null) {
            throw new IllegalArgumentException("A transaction must belong to a student.");
        }
        this.transactionId = transactionId.trim();
        this.student = student;
        this.status = TransactionStatus.PENDING;
        this.totalPaid = 0.0;
    }

    public void addCharge(Charge charge) {
        if (status != TransactionStatus.PENDING) {
            throw new IllegalStateException("Transaction " + transactionId + " is already " + status
                    + "; no more charges can be added.");
        }
        if (charge == null) {
            throw new IllegalArgumentException("Charge cannot be null.");
        }
        for (Charge existing : charges) { //checks the current charge to the arrayList charges
            if (existing.getChargeId().equalsIgnoreCase(charge.getChargeId())) {
                throw new IllegalArgumentException("Charge " + charge.getChargeId()
                        + " is already in this transaction.");
            }
        }
        if (charge instanceof Penalty) { //checks if the charge is an instance of Penalty
            Penalty p = (Penalty) charge; //downcasts charge to penalty
            if (p.getStatus() == PenaltyStatus.PAID) {
                throw new IllegalArgumentException("A paid penalty cannot be added again.");
            }
            if (containsPenaltyFor(p.getRelatedSessionId(), p.getReason())) {
                throw new IllegalArgumentException("A penalty for '" + p.getReason().getLabel()
                        + "' on session " + p.getRelatedSessionId() + " already exists.");
            }
        }
        charges.add(charge);
    }
 
    public double calculateTotal() {
        double total = 0.0;
        for (Chargeable c : charges) {
            total += c.calculateCost();
        }
        return total;
    }

    public double processPayment(double amountTendered) {
        if (status != TransactionStatus.PENDING) {
            throw new IllegalStateException("Transaction " + transactionId + " is already " + status + ".");
        }
        if (charges.isEmpty()) {
            throw new IllegalStateException("Transaction " + transactionId + "has no charges to pay.");
        }
        double total = calculateTotal();
        if (!Double.isFinite(amountTendered) || amountTendered < total) {
            throw new IllegalArgumentException(String.format(
                    "Insufficient payment: PHP %.2f tendered, PHP %.2f due.", amountTendered, total));
        }

        for (Charge c : charges) {
            if (c instanceof Penalty && ((Penalty) c).getStatus() == PenaltyStatus.PAID) {
                throw new IllegalStateException("A penalty has already been settled.");
            }
        }
        this.totalPaid = total;
        this.amountTendered = amountTendered;
        this.change = amountTendered - total;
        this.status = TransactionStatus.PAID;

        for (Charge c : charges) {
            if (c instanceof Penalty && ((Penalty) c).getStatus() == PenaltyStatus.UNPAID){
                ((Penalty) c).markPaid();
            }
        }

        return change;
    }

    public void cancel() {
        if (status != TransactionStatus.PENDING) {
            throw new IllegalStateException("Only a pending transaction can be cancelled.");
        }
        status = TransactionStatus.CANCELLED;
    }

    public boolean containsPenaltyFor(String sessionId, PenaltyReason reason) {
        for (Charge c : charges) {
            if (c instanceof Penalty && ((Penalty) c).isSameEvent(sessionId, reason)) {
                return true;
            }
        }
        return false;
    }

    public List<Charge> getCharges() {
        return List.copyOf(charges);
    }

    public String getTransactionId() {
        return transactionId;
    }
 
    public Student getStudent() {
        return student;
    }
 
    public TransactionStatus getStatus() {
        return status;
    }
 
    public double getTotalPaid() {
        return totalPaid;
    }
    public double getAmountTendered() { return amountTendered; }
    public double getChange() { return change; }
}
