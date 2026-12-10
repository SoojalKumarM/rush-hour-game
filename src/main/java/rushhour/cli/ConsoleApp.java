package rushhour.cli;

import java.io.PrintStream;
import java.util.Scanner;
import rushhour.ai.MoveStrategy;
import rushhour.db.BoardRepository;
import rushhour.model.Board;

/** The main menu: play the current board, edit it, show it or quit. */
public class ConsoleApp {

    private final Scanner in;
    private final PrintStream out;
    private final BoardRepository repository;
    private final MoveStrategy machine;
    private Board current;

    /**
     * Creates the application.
     *
     * @param in         command input
     * @param out        output
     * @param repository database access for the editor
     * @param machine    the opponent's strategy
     * @param initial    the board that is loaded at start
     */
    public ConsoleApp(Scanner in, PrintStream out, BoardRepository repository, MoveStrategy machine, Board initial) {
        this.in = in;
        this.out = out;
        this.repository = repository;
        this.machine = machine;
        this.current = initial;
    }

    /** Runs the menu loop until the user types quit or the input ends. */
    public void run() {
        out.println("=== Two-player Rush Hour ===");
        while (true) {
            out.print("menu (play / edit / show / quit)> ");
            out.flush();
            if (!in.hasNextLine()) {
                return;
            }
            switch (in.nextLine().trim().toLowerCase()) {
                case "play" -> {
                    if (current.isPlayable()) {
                        new GameConsole(in, out, machine).run(current);
                    } else {
                        out.println("The board needs hero cars A and B. Use 'edit' first.");
                    }
                }
                case "edit" -> new BoardEditor(in, out, repository).run(current).ifPresent(b -> current = b);
                case "show" -> out.println(BoardPrinter.render(current));
                case "quit" -> {
                    out.println("Bye!");
                    return;
                }
                default -> out.println("Commands: play, edit, show, quit");
            }
        }
    }
}
