package app;

import resources.*;
import services.*;
import sessions.ComputerSession;
import transactions.*;
import transactions.PaperPurchase.PaperSize;
import transactions.Transaction.TransactionStatus;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static app.Dashboard.*;

public class ERCMenu {
    private final Scanner input;
    private final ERCSystem system;
    private final Dashboard dashboard;
    private static final DateTimeFormatter REPORT_TIME = DateTimeFormatter.ofPattern("MM/dd HH:mm");

    public ERCMenu(Scanner input, ERCSystem system, Dashboard dashboard) {
        this.input = input;
        this.system = system;
        this.dashboard = dashboard;
    }

    private void table(String title, String[] headers, String[]... rows) {
        int[] widths = new int[headers.length];

        for (int i = 0; i < headers.length; i++) {
            widths[i] = headers[i].length();
            for (String[] row : rows) widths[i] = Math.max(widths[i], row[i].length());
        }

        StringBuilder border = new StringBuilder("+");
        for (int width : widths) border.append("-".repeat(width + 2)).append('+');
        int padding = Math.max(0, (border.length() - title.length()) / 2);
        dashboard.printUI("\n" + CYAN + BOLD + " ".repeat(padding) + title + RESET + "\n");
        dashboard.printUI(CYAN + border + RESET + "\n");
        row(headers, widths, CYAN + BOLD);
        dashboard.printUI(CYAN + border + RESET + "\n");
        for (String[] values : rows) row(values, widths, WHITE);

        if (rows.length == 0) {
            String empty = "No records.";
            if (border.length() - 4 >= empty.length()) {
                dashboard.printUI(WHITE + "| " + String.format("%-" + (border.length()-4) + "s", empty) + " |" + RESET + "\n");
            }
        }

        dashboard.printUI(CYAN + border + RESET + "\n");
        if (rows.length == 0 && border.length() - 4 < 11) System.out.println("No records.");
    }

    private void row(String[] values, int[] widths, String color) {
        StringBuilder line = new StringBuilder(color).append('|');

        for (int i = 0; i < values.length; i++) {
            line.append(' ').append(values[i]).append(" ".repeat(widths[i] - values[i].length())).append(" |");
        }
        dashboard.printUI(line + RESET + "\n");
    }

    private void menu(String title, String[]... options) {
        table(title, new String[]{"Option", "Description"}, options);
    }

    private String read(String prompt) {
        dashboard.printUI(CYAN + prompt + RESET);
        return input.hasNextLine() ? input.nextLine().trim() : null;
    }

    private int number(String prompt) {
        String value = read(prompt);
        if (value == null) return -2;
        try { int parsed = Integer.parseInt(value); return parsed == -2 ? -1 : parsed; }
        catch (NumberFormatException e) { return -1; }
    }

    private boolean back(int choice) { 
        return choice == 0 || choice == -2; 
    }
    
    private void error(String text) { 
        dashboard.printUI(RED + text + RESET + "\n"); 
    }
    
    private void success(String text) { 
        dashboard.printUI(GREEN + text + RESET + "\n"); 
    }
    
    private void screen() { 
        dashboard.openResultScreen(); 
    }
    
    private static String money(double amount) { 
        return String.format(Locale.ENGLISH, "PHP %.2f", amount); 
    }
    
    private boolean serviceOpen() {
        if (system.isOpen(system.sessionNow())) return true;
        
        error("The ERC is currently CLOSED. Document Services are unavailable.");
        return false;
    }

    public void documentServices() {
        while (true) {
            screen();
            if (!serviceOpen()) { 
                dashboard.pause(input); 
                return; 
            }
            
            menu("DOCUMENT SERVICES - DO YOU HAVE PAPER?", new String[]{"[1]", "Yes"}, new String[]{"[2]", "No"}, new String[]{"[0]", "Back to Dashboard"});
            int paper = number("Select option: ");
            if (back(paper)) return;
            screen();
            
            if (!serviceOpen()) { 
                dashboard.pause(input); return; 
            }
            
            if (paper == 2) {
                paperPurchase();
            } else if (paper == 1) {
                menu("AVAILABLE DOCUMENT SERVICES",
                    new String[]{"[1]", "Printing"}, new String[]{"[2]", "Scanning"},
                    new String[]{"[3]", "Photocopy"}, new String[]{"[0]", "Back"}, new String[]{"[4]", "Back to Dashboard"});
                int choice = number("Select option: ");
                if (choice == -2 || choice == 4) return;
                if (choice == 0) continue;
                screen();
                if (!serviceOpen()) { dashboard.pause(input); return; }
                switch (choice) {
                    case 1: printing(); break;
                    case 2: scanning(); break;
                    case 3: photocopy(); break;
                    default: error("Invalid document service.");
                }
            } else error("Invalid option.");
            
            if (!dashboard.pause(input)) return;
        }
    }

    private int pages() {
        int count = number("Number of pages (0 to cancel): ");
        if (back(count)) return 0;
        
        String message = DocumentService.checkPageCount(count);
        if (!message.isEmpty()) { error(message); return 0; }
        return count;
    }

    private void printing() {
        if (!system.getPrinter().isAvailable()) { 
            error("Printer is unavailable: " + system.getPrinter().getStatus()); 
            return; 
        }
        
        table("PRINTING SERVICES", new String[]{"Option", "Printing Type", "Rate / Page"},
            new String[]{"[1]", "Black & White", money(PrintingService.rateFor(DocumentService.BLACK_AND_WHITE, PrintingService.NONE))}, new String[]{"[2]", "Colored - Minimum", money(PrintingService.rateFor(DocumentService.COLORED, PrintingService.MINIMUM))},
            new String[]{"[3]", "Colored - Half", money(PrintingService.rateFor(DocumentService.COLORED, PrintingService.HALF))}, new String[]{"[4]", "Colored - Full", money(PrintingService.rateFor(DocumentService.COLORED, PrintingService.FULL))},
            new String[]{"[0]", "Back", "-"});
        
        int choice = number("Select printing type: ");
        if (back(choice)) return;
        
        if (choice < 1 || choice > 4) { 
            error("Invalid printing type."); 
            return; 
        }
        
        String type = choice == 1 ? DocumentService.BLACK_AND_WHITE : DocumentService.COLORED;
        String[] coverage = {PrintingService.NONE, PrintingService.MINIMUM, PrintingService.HALF, PrintingService.FULL};
        int count = pages();
        
        if (count == 0) return;
        screen();
        processService(new PrintingService(system.nextChargeId("PRINT"), type, coverage[choice - 1], count, system.sessionNow().toLocalDate()));
    }

    private void scanning() {
        table("SCANNING SERVICES", new String[]{"Service", "Rate / Page"}, new String[]{"Document Scanning", money(ScanningService.RATE_PER_PAGE)});
        int count = pages();
        
        if (count == 0) return;
        screen();
        processService(new ScanningService(system.nextChargeId("SCAN"), count, system.sessionNow().toLocalDate()));
    }

    private void photocopy() {
        table("PHOTOCOPY SERVICES", new String[]{"Option", "Photocopy Type", "Rate / Page"}, new String[]{"[1]", "Black & White", money(PhotocopyService.rateFor(DocumentService.BLACK_AND_WHITE))}, new String[]{"[2]", "Colored", money(PhotocopyService.rateFor(DocumentService.COLORED))}, new String[]{"[0]", "Back", "-"});
        int choice = number("Select photocopy type: ");
        if (back(choice)) return;
        
        if (choice != 1 && choice != 2) { 
            error("Invalid photocopy type."); 
            return; 
        }
        
        screen();
        menu("PHOTOCOPY PAPER SIZE", new String[]{"[1]", "Short"}, new String[]{"[2]", "A4"}, new String[]{"[0]", "Back"});
        int size = number("Select paper size: ");
        if (back(size)) return;
        
        if (size != 1 && size != 2) { 
            error("Invalid paper size."); 
            return; 
        }
        
        int count = pages();
        if (count == 0) return;
        screen();
        processService(new PhotocopyService(system.nextChargeId("COPY"), choice == 1 ? DocumentService.BLACK_AND_WHITE : DocumentService.COLORED, size == 1 ? DocumentService.SHORT : DocumentService.A4, count, system.sessionNow().toLocalDate()));
    }

    private Student readStudent() {
        while (true) {
            String id = read("Student ID (0 to cancel): ");
            if (id == null || id.equals("0")) return null;
            
            if (id.isEmpty()) { 
                error("Student ID is required."); 
                continue; 
            }
            
            try { 
                return system.getOrCreateStudent(id); 
            }
                
            catch (IllegalArgumentException e) { 
                error(e.getMessage()); 
            }
        }
    }

    private void processService(DocumentService service) {
        if (!serviceOpen()) return;
        
        Student student = readStudent();
        if (student == null || !serviceOpen()) return;
        
        Transaction transaction = system.createTransaction(student, service);
        Printer printer = service instanceof PrintingService ? system.getPrinter() : null;
        
        if (!collectPayment(transaction, true, printer)) { 
            transaction.cancel(); 
            error("Service cancelled; no payment collected."); 
            return;
        }
        
        try { 
            animateProcessing(service.getDescription()); 
        }
            
        finally { 
            if (printer != null) printer.finishPrint(); 
        }
        
        screen();
        success(service.getDescription() + " completed successfully!");
        receipt(transaction);
    }

    private void animateProcessing(String message) {
        if (!dashboard.isLiveTerminal()) return;
        for (int i = 0; i < 6; i++) {
            screen();
            if (i % 2 == 0) dashboard.printUI(YELLOW + BOLD + "\n       " + message + "..." + RESET + "\n");
            try { Thread.sleep(400); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
        }
    }

    private void paperPurchase() {
        if (!serviceOpen()) return;
        
        PaperSize[] sizes = PaperSize.values();
        String[][] rows = new String[sizes.length + 1][];
        
        for (int i = 0; i < sizes.length; i++) {
            PaperSize size = sizes[i];
            rows[i] = new String[]{"[" + (i + 1) + "]", size.getLabel(), String.valueOf(size.getSheetsPerBundle()), money(size.getBundlePrice())};
        }
        
        rows[sizes.length] = new String[]{"[0]", "Back", "-", "-"};
        table("PAPER PURCHASE", new String[]{"Option", "Paper Size", "Bundle Sheets", "Per Bundle"}, rows);
        int choice = number("Select paper size: ");
        if (back(choice)) return;
        
        if (choice < 1 || choice > sizes.length) { 
            error("Invalid paper size."); 
            return; 
        }
        
        PaperSize size = sizes[choice - 1];
        screen();
        if (!serviceOpen()) return;
        table("PAPER PURCHASE", new String[]{"Paper Size", "Bundle Sheets", "Per Bundle"}, new String[]{size.getLabel(), String.valueOf(size.getSheetsPerBundle()), money(size.getBundlePrice())});
        int quantity = number("Number of bundles (0 to cancel): ");
        if (back(quantity)) return;
        
        if (quantity < 1) { 
            error("Quantity must be positive."); 
            return; 
        }
        
        screen();
        if (!serviceOpen()) return;
        Student student = readStudent();
        if (student == null || !serviceOpen()) return;
        Transaction transaction = system.createTransaction(student, new PaperPurchase(system.nextChargeId("PAPER"), size, quantity));
        
        if (!collectPayment(transaction, true)) {
            transaction.cancel();
            error("Paper purchase cancelled.");
            return;
        }
        
        screen();
        success("Paper purchase completed. Select YES in Document Services to continue with a service.");
        receipt(transaction);
    }

    public void penaltySettlement() {
        List<Transaction> pending = system.getPendingPenalties();
        List<String[]> rows = new ArrayList<>();
        
        for (int i = 0; i < pending.size(); i++) {
            Transaction tx = pending.get(i);
            Penalty penalty = tx.getCharges().stream().filter(c -> c instanceof Penalty p && p.getStatus() == Penalty.PenaltyStatus.UNPAID).map(c -> (Penalty) c).findFirst().orElseThrow();
            rows.add(new String[]{"[" + (i+1) + "]", tx.getStudent().getStudentId(), penalty.getRelatedSessionId(), money(tx.calculateTotal())});
        }
        
        table("PENALTY SETTLEMENT - UNPAID PENALTIES", new String[]{"Option", "Student ID", "Session ID", "Penalty"}, rows.toArray(new String[0][]));
        if (pending.isEmpty()) { 
            System.out.println("No unpaid penalties."); 
            return; 
        }
        
        System.out.println("[0] Back to Dashboard");
        int choice = number("Select penalty number: ");
        if (back(choice)) return;
        
        if (choice < 1 || choice > pending.size()) { 
            error("Invalid penalty selection."); 
            return; 
        }
        
        screen();
        Transaction tx = pending.get(choice-1);
        
        if (collectPayment(tx, false)) { 
            screen(); 
            success("Penalty settled."); receipt(tx); 
        }
        else error("Payment cancelled. Penalty remains unpaid.");
    }

    private boolean collectPayment(Transaction tx, boolean sale) {
        return collectPayment(tx, sale, null);
    }

    private boolean collectPayment(Transaction tx, boolean sale, Printer printer) {
        List<String[]> rows = new ArrayList<>();
        
        for (Charge charge : tx.getCharges()) rows.add(new String[]{charge.getDescription(), money(charge.calculateCost())});
        rows.add(new String[]{"TOTAL DUE", money(tx.calculateTotal())});
        table("PAYMENT - " + tx.getTransactionId() + " / " + tx.getStudent().getStudentId(), new String[]{"Charge", "Amount"}, rows.toArray(new String[0][]));
        
        while (true) {
            if (sale && !serviceOpen()) return false;
            String value = read("Amount tendered (0 to cancel): ");
            if (value == null) return false;
            
            try {
                if (!value.matches("[0-9]+(?:\\.[0-9]{1,2})?")) {
                    throw new IllegalArgumentException("Enter a nonnegative amount with at most two decimal places.");
                }
                
                double tendered = Double.parseDouble(value);
                if (tendered == 0) return false;
                if (sale && !serviceOpen()) return false;
                
                if (printer != null && !printer.startPrint()) { 
                    error("Printer is unavailable."); return false; 
                }
                
                boolean paid = false;
                try {
                    tx.processPayment(tendered);
                    paid = true;
                    return true;
                } finally {
                    if (printer != null && !paid) printer.finishPrint();
                }
            } catch (IllegalArgumentException e) { 
                error("Invalid payment: " + e.getMessage()); 
            }
        }
    }

    private void receipt(Transaction tx) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Transaction ID", tx.getTransactionId()});
        rows.add(new String[]{"Student ID", tx.getStudent().getStudentId()});
        rows.add(new String[]{"Payment Status", tx.getStatus().name()});
        for (Charge charge : tx.getCharges()) {
            rows.add(new String[]{"Service / Charge", charge.getDescription()});
            rows.add(new String[]{"Charge ID", charge.getChargeId()});
            if (charge instanceof DocumentService service) {
                rows.add(new String[]{"Date", service.getServiceDate().toString()});
                rows.add(new String[]{"Pages", String.valueOf(service.getPageCount())});
                rows.add(new String[]{"Rate Per Page", money(service.getRate())});
            } else if (charge instanceof PaperPurchase paper) {
                rows.add(new String[]{
                    "Bundles Purchased",
                    String.valueOf(paper.getBundleQuantity())
                });

                rows.add(new String[]{
                    "Price Per Bundle",
                    money(paper.getPaperSize().getBundlePrice())
                });

                long sheets = paper.getTotalSheets();

                rows.add(new String[]{
                    "Sheets Purchased",
                    String.valueOf(sheets)
                });
            }
        }
        rows.add(new String[]{"Total Cost", money(tx.calculateTotal())});
        rows.add(new String[]{"Amount Given", money(tx.getAmountTendered())});
        rows.add(new String[]{"Change", money(tx.getChange())});
        table("TRANSACTION RECEIPT", new String[]{"Details", "Information"}, rows.toArray(new String[0][]));
    }

    public void resourceManagement() {
        while (true) {
            screen();
            menu("RESOURCE MANAGEMENT", new String[]{"[1]", "Manage Computer Seats"}, new String[]{"[2]", "Manage Printer"}, new String[]{"[0]", "Back to Dashboard"});
            int choice = number("Select option: ");
            if (back(choice)) return;
            screen();
            if (choice == 1) manageComputers();
            else if (choice == 2) managePrinter();
            else error("Invalid option.");
            if (!dashboard.pause(input)) return;
        }
    }

    private void manageComputers() {
        int half = ComputerInventory.TOTAL_COMPUTERS / 2;
        String[][] rows = new String[half][4];
        
        for (int i = 0; i < ComputerInventory.TOTAL_COMPUTERS; i++) {
            Computer computer = system.getComputerInventory().getComputerBySeat(i+1);
            int r = i % half, c = (i / half) * 2;
            rows[r][c] = String.format("[%02d]", i+1);
            rows[r][c+1] = computer.getStatus().name();
        }
        
        table("COMPUTER RESOURCE STATUS", new String[]{"Seat", "Status", "Seat", "Status"}, rows);
        int seat = number("Select seat number (0 to return): ");
        if (back(seat)) return;
        
        Computer computer = system.getComputerInventory().getComputerBySeat(seat);
        if (computer == null) { 
            error("Seat must be from 1 to " + ComputerInventory.TOTAL_COMPUTERS + "."); 
            return; 
        }
        
        screen();
        manageResource(computer);
    }

    private void managePrinter() { 
        manageResource(system.getPrinter()); 
    }

    private void manageResource(ERCResource resource) {
        table("RESOURCE DETAILS", new String[]{"Resource ID", "Type", "Status"}, new String[]{resource.getResourceId(), resource.getResourceType(), resource.getStatus().name()});
        menu("UPDATE RESOURCE STATUS", new String[]{"[1]", "Set Maintenance / Unavailable"}, new String[]{"[2]", "Set Available"}, new String[]{"[0]", "Back"});
        int choice = number("Select option: ");
        if (back(choice)) return;
        
        if (choice != 1 && choice != 2) { 
            error("Invalid status selection."); 
            return; 
        }
        
        try {
            synchronized (system.sessionLock()) {
                if (choice == 1) resource.setMaintenance();
                else resource.setAvailable();
            }
            screen();
            table("RESOURCE STATUS UPDATED", new String[]{"Resource ID", "Status"}, new String[]{resource.getResourceId(), resource.getStatus().name()});
            success("Resource status updated successfully.");
        } catch (IllegalStateException e) { error("Cannot change an occupied resource. End its active session first."); }
    }

    public void showReports() {
        while (true) {
            screen();
            menu("SYSTEM REPORTS", new String[]{"[1]", "Computer Sessions Report"}, new String[]{"[2]", "Document Services Report"}, new String[]{"[0]", "Back to Dashboard"});
            int choice = number("Select report: ");
            if (back(choice)) return;
            screen();
            
            if (choice == 1) sessionReport();
            else if (choice == 2) serviceReport();
            else error("Invalid report selection.");
            if (!dashboard.pause(input)) return;
        }
    }

    private void sessionReport() {
        LocalDateTime now = system.sessionNow();
        List<String[]> rows = new ArrayList<>();
        for (ComputerSession session : system.getSessions()) {
            rows.add(new String[]{session.getSessionId(), session.getStudent().getStudentId(), String.format("%02d", session.getComputer().getSeatNumber()),
                session.getStartTime().format(REPORT_TIME), session.getScheduledEndTime().format(REPORT_TIME),
                session.getEndTime() == null ? "-" : session.getEndTime().format(REPORT_TIME), session.getStatus(now)});
        }
        
        table("COMPUTER SESSIONS REPORT - ALL RECORDS", new String[]{"Session", "Student ID", "Seat", "Time In", "Expected Out", "Actual Out", "Status"}, rows.toArray(new String[0][]));
        System.out.println("Total sessions: " + rows.size());
        List<String[]> penalties = new ArrayList<>();
        double collected = 0, outstanding = 0;
        
        for (Transaction tx : system.getTransactions()) {
            for (Charge charge : tx.getCharges()) if (charge instanceof Penalty penalty) {
                penalties.add(new String[]{tx.getTransactionId(), tx.getStudent().getStudentId(), penalty.getRelatedSessionId(), money(penalty.calculateCost()), tx.getStatus().name()});
                if (tx.getStatus() == TransactionStatus.PAID) collected += penalty.calculateCost();
                else if (tx.getStatus() == TransactionStatus.PENDING) outstanding += penalty.calculateCost();
            }
        }
        
        table("SESSION PENALTY REPORT", new String[]{"Transaction", "Student ID", "Session", "Penalty", "Status"}, penalties.toArray(new String[0][]));
        table("PENALTY SUMMARY", new String[]{"Collected", "Outstanding"}, new String[]{money(collected), money(outstanding)});
    }

    private void serviceReport() {
        List<String[]> services = new ArrayList<>(), papers = new ArrayList<>();
        double serviceRevenue = 0, paperRevenue = 0;
        
        for (Transaction tx : system.getTransactions()) {
            for (Charge charge : tx.getCharges()) {
                if (charge instanceof DocumentService service) {
                    services.add(new String[]{tx.getTransactionId(), tx.getStudent().getStudentId(), service.getDescription(), service.getServiceDate().toString(), String.valueOf(service.getPageCount()), money(service.calculateCost()), tx.getStatus().name()});
                    if (tx.getStatus() == TransactionStatus.PAID) serviceRevenue += service.calculateCost();
                } else if (charge instanceof PaperPurchase paper) {
                    papers.add(new String[]{tx.getTransactionId(), tx.getStudent().getStudentId(), paper.getPaperSize().getLabel(), String.valueOf(paper.getBundleQuantity()), money(paper.calculateCost()), tx.getStatus().name()});
                    if (tx.getStatus() == TransactionStatus.PAID) paperRevenue += paper.calculateCost();
                }
            }
        }
        
        table("DOCUMENT SERVICES REPORT - ALL RECORDS", new String[]{"Transaction", "Student ID", "Service", "Date", "Pages", "Cost", "Status"}, services.toArray(new String[0][]));
        table("PAPER PURCHASE REPORT", new String[]{"Transaction", "Student ID", "Paper", "Bundles", "Cost", "Status"}, papers.toArray(new String[0][]));
        table("DOCUMENT SERVICES SUMMARY", new String[]{"Service Revenue", "Paper Revenue", "Total Collected"}, new String[]{money(serviceRevenue), money(paperRevenue), money(serviceRevenue+paperRevenue)});
    }
}
