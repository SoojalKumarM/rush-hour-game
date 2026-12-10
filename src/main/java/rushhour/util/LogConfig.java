package rushhour.util;

import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Sends all log messages of the program (logger names starting with "rushhour") to a file. */
public final class LogConfig {

    private LogConfig() {
    }

    /**
     * Configures logging to append to a file instead of the console (the console is used by the game).
     *
     * @param fileName the log file, e.g. "rush-hour.log"
     */
    public static void init(String fileName) {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tF %1$tT %4$-7s %3$s - %5$s%n");
        Logger root = Logger.getLogger("rushhour");
        root.setUseParentHandlers(false);
        root.setLevel(Level.INFO);
        try {
            Handler handler = new FileHandler(fileName, true);
            handler.setFormatter(new SimpleFormatter());
            root.addHandler(handler);
        } catch (IOException e) {
            System.err.println("Warning: cannot open log file " + fileName + ": " + e.getMessage());
        }
    }
}
