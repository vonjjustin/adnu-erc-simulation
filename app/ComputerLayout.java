package app;

import Sessions.ComputerSession;
import java.time.LocalDateTime;
import java.util.List;
import static app.Dashboard.*;

/** Application display adapter: inherits the one resource layout and its 32 seats. */
public class ComputerLayout extends Resources.ComputerLayout {
    public String[] getDisplayRows(List<ComputerSession> sessions, LocalDateTime now) {
        String[] rows = getPinnedLayoutRows();
        for (ComputerSession session : sessions) {
            if (session.getActualTimeOut() == null && session.isOverdue(now)) {
                String seat = String.format("%02d", session.getComputer().getSeatNumber());
                for (int i = 0; i < rows.length; i++) {
                    rows[i] = rows[i].replace(BOLD + RED + seat + RESET, BOLD + MAGENTA + seat + RESET);
                }
            }
        }
        for (int i = 0; i < rows.length; i++) {
            rows[i] = rows[i].replace("]      [", "]            [").replace("] [", "][").stripTrailing()
                .replace("[" + BOLD, WHITE + "[" + BOLD)
                .replace(RESET + "]", RESET + WHITE + "]" + RESET);
        }
        return rows;
    }
}
