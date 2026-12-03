package modules;

import modules.transactions.classes.*;
import modules.transactions.enums.*;

public class Main {
    public static void main(String[] args) {
        Transaction transaction1 = new Transaction(1, 100.0, TransactionType.DEPOSIT);
        Transaction transaction2 = new Transaction(2, 50.0, TransactionType.WITHDRAWAL);

        System.out.println(transaction1);
        System.out.println(transaction2);
    }
}