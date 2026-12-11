package transactions;

import java.util.ArrayList;
import java.util.List;
import resources.Student;
import transactions.Penalty.PenaltyReason;
import transactions.Penalty.PenaltyStatus;

public class Transaction {
    public enum TransactionStatus {
        PENDING,
        PAID,
        CANCELLED,
        WAIVED
    }

    private final String transactionId;
    private final Student student;
    private final List<Charge> charges = new ArrayList<>();
    private TransactionStatus status;
    private double totalPaid;
    private double amountTendered;
    private double change;

    public Transaction(String transactionId, Student student) {
        if (transactionId == null || transactionId.trim().isEmpty()) {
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
            throw new IllegalStateException("Transaction " + transactionId + " is already " + status + "; no more charges can be added.");
        }

        if (charge == null) {
            throw new IllegalArgumentException("Charge cannot be null.");
        }

        for (Charge existing : charges) {
            if (existing.getChargeId().equalsIgnoreCase(charge.getChargeId())) {
                throw new IllegalArgumentException("Charge " + charge.getChargeId() + " is already in this transaction.");
            }
        }

        if (charge instanceof Penalty p) {
            if (p.getStatus() != PenaltyStatus.UNPAID) {
                throw new IllegalArgumentException("A settled or waived penalty cannot be added again.");
            }
            if (containsPenaltyFor(p.getRelatedSessionId(), p.getReason())) {
                throw new IllegalArgumentException("A penalty for '" + p.getReason().getLabel() + "' on session " + p.getRelatedSessionId() + " already exists.");
            }
        }

        charge.attachTo(this);
        charges.add(charge);
    }

    public double calculateTotal() {
        if (status == TransactionStatus.PAID) return totalPaid;
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (Charge c : charges) {
            total = total.add(currency(Charge.costOf(c)));
        }
        return currency(total.doubleValue()).doubleValue();
    }

    private static java.math.BigDecimal currency(double amount) {
        if (!Double.isFinite(amount) || amount < 0 || amount > 1_000_000_000_000.0)
            throw new IllegalArgumentException("Amount must be finite, nonnegative and at most PHP 1 trillion.");
        try { return java.math.BigDecimal.valueOf(amount).setScale(2, java.math.RoundingMode.UNNECESSARY); }
        catch (ArithmeticException e) { throw new IllegalArgumentException("Amount must have at most two decimal places."); }
    }

    public double processPayment(double amountTendered) {
        if (status != TransactionStatus.PENDING) {
            throw new IllegalStateException("Transaction " + transactionId + " is already " + status + ".");
        }

        if (charges.isEmpty()) {
            throw new IllegalStateException("Transaction " + transactionId + " has no charges to pay.");
        }

        double total = calculateTotal();

        currency(amountTendered);
        if (amountTendered < total) {
            throw new IllegalArgumentException(String.format("Insufficient payment: PHP %.2f tendered, PHP %.2f due.", amountTendered, total));
        }

        for (Charge c : charges) {
            if (c instanceof Penalty penalty && penalty.getStatus() == PenaltyStatus.PAID) {
                throw new IllegalStateException("A penalty has already been settled.");
            }
        }

        this.totalPaid = total;
        this.amountTendered = amountTendered;
        this.change = currency(amountTendered).subtract(currency(total)).doubleValue();
        this.status = TransactionStatus.PAID;

        for (Charge c : charges) {
            if (c instanceof Penalty penalty && penalty.getStatus() == PenaltyStatus.UNPAID){
                penalty.settleFromTransaction();
            }
        }

        return change;
    }

    public void waivePenalties() {
        if (status != TransactionStatus.PENDING || charges.isEmpty() || charges.stream().anyMatch(c -> !(c instanceof Penalty p) || p.getStatus() != PenaltyStatus.UNPAID)) {
            throw new IllegalStateException("Only a pending transaction of unpaid penalties can be waived.");
        }
        for (Charge c : charges) ((Penalty) c).waiveFromTransaction();
        status = TransactionStatus.WAIVED;
    }

    public void cancel() {
        if (status != TransactionStatus.PENDING) {
            throw new IllegalStateException("Only a pending transaction can be cancelled.");
        }

        if (charges.stream().anyMatch(c -> c instanceof Penalty)) throw new IllegalStateException("Assessed penalties must be paid or explicitly waived.");
        status = TransactionStatus.CANCELLED;
    }

    public boolean containsPenaltyFor(String sessionId, PenaltyReason reason) {
        for (Charge c : charges) {
            if (c instanceof Penalty penalty && penalty.isSameEvent(sessionId, reason)) {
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
    public double getAmountTendered() { 
        return amountTendered; 
    }

    public double getChange() { 
        return change; 
    }
}