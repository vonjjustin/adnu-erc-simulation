public class ComputerLayout {
    //to store 32 computer object 
    private Computer[] computers;
    
    //ANSI color code to show status of computer
    private static final String GREEN = "\u001B[92m";
    private static final String RED = "\u001B[91m";
    private static final String YELLOW = "\u001B[93m";
    private static final String BOLD = "\u001B[1m"; 
    private static final String DEFAULT = "\u001B[0m";
    
    //to show arrangement of computers (0 - means empty space or aisle
    private int[][] seatLayout = {
        {1, 2, 3, 4, 0, 5, 6, 7, 8},
        {9, 10, 11, 12, 0, 13, 14, 15, 16},
        {17, 18, 19, 20, 0, 21, 22, 23, 24},
        {25, 26, 27, 28, 0, 0, 0, 0, 0},
        {29, 30, 31, 32, 0, 0, 0, 0, 0}
    };
    
    public ComputerLayout() {
        computers = new Computer[32];
        
        //to create 32 computers
        for (int i = 0; i < computers.length; i++) {
            
            //creating computer id in 2 digit format
            String compID = String.format("COMP%02d", i + 1);
            
            //creating seat Number
            int seatNumber = i + 1;
            
            computers[i] = new Computer(compID, seatNumber);
        }
    }
    
    public Computer getCompSeat(int seatNumber) {
        
        if (seatNumber < 1 || seatNumber > 32) {
            return null;
        }
        
        return computers[seatNumber - 1];
    }
    
    public void displayLayout() {
        //test
        System.out.println("\n==============================================");
        System.out.println("              ERC COMPUTER LAYOUT");
        System.out.println("==============================================\n");
        
         for (int row = 0; row < seatLayout.length; row++) {
            for (int col = 0; col < seatLayout[row].length; col++) {
                
                int seatNumber = seatLayout[row][col];
                
                //to dislpay empty space or aisle
                if (seatNumber == 0) {
                    System.out.printf("%-12s", " "); //this displayes empty space
                }
                else {
                    Computer compseat = getCompSeat(seatNumber);
                    
                    String status;
                    String color;
                    
                    //to show computer status
                    switch(compseat.getStatus()) {
                        case AVAILABLE: 
                            status = "AV";
                            color = GREEN;  //available
                            break;
                        
                        case IN_USE: 
                            status = "IN";
                            color = RED;    //occupied
                            break;
                        
                        case MAINTENANCE: 
                            status = "MT";
                            color = YELLOW; //maintenance
                            break;
                        
                        default:
                            status = " ";
                            color = DEFAULT;
                    }
                    String display = "[" + BOLD + color + String.format("%02d", seatNumber) + DEFAULT + "]";
                    System.out.printf("%-12s", display);
                }
            }
            System.out.println("\n");
         }
    }
}