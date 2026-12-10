package rushhour.cli;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import rushhour.db.BoardRepository;
import rushhour.db.RepositoryException;
import rushhour.io.BoardLoader;
import rushhour.model.Board;
import rushhour.model.Orientation;
import rushhour.model.Vehicle;

/** The text interface of the board editor: build, change, save to the database, load, import/export files. */
public class BoardEditor {

    private static final String HELP = String.join("\n",
            "Editor commands:",
            "  show                         draw the board",
            "  new <rows> <cols>            start an empty board (1-26 each)",
            "  add <id> <cell> <len> <h|v>  e.g. add C c1 2 v   (A = your hero, B = machine hero, both horizontal)",
            "  remove <id>                  remove a vehicle",
            "  save <name> | load <name> | list | delete <name>    (database)",
            "  import <file> | export <file>                       (text file)",
            "  done                         leave the editor keeping the board",
            "  cancel                       leave the editor and discard changes");

    private final Scanner in;
    private final PrintStream out;
    private final BoardRepository repository;
    private Board board;

    /**
     * Creates the editor.
     *
     * @param in         command input
     * @param out        output
     * @param repository where boards are saved
     */
    public BoardEditor(Scanner in, PrintStream out, BoardRepository repository) {
        this.in = in;
        this.out = out;
        this.repository = repository;
    }

    /**
     * Runs the editor until 'done' or 'cancel'.
     *
     * @param start the board to start editing
     * @return the edited board on 'done', empty on 'cancel' or end of input
     */
    public Optional<Board> run(Board start) {
        board = start;
        out.println(HELP);
        while (true) {
            out.println(BoardPrinter.render(board));
            out.print("edit> ");
            out.flush();
            if (!in.hasNextLine()) {
                return Optional.empty();
            }
            String line = in.nextLine().trim();
            if (line.equalsIgnoreCase("done")) {
                return Optional.of(board);
            }
            if (line.equalsIgnoreCase("cancel")) {
                return Optional.empty();
            }
            try {
                execute(line);
            } catch (IllegalArgumentException | RepositoryException | IOException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    /**
     * Executes one editor command.
     *
     * @param line the command line
     * @throws IOException if a file command fails
     */
    private void execute(String line) throws IOException {
        String[] t = line.split("\\s+");
        switch (t[0].toLowerCase()) {
            case "" -> { }
            case "show" -> { }
            case "help" -> out.println(HELP);
            case "new" -> {
                need(t, 3);
                board = Board.empty(parseSize(t[1]), parseSize(t[2]));
            }
            case "add" -> {
                need(t, 5);
                board = board.withVehicle(new Vehicle(parseId(t[1]), Notation.parsePosition(t[2], board),
                        parseNumber(t[3]), parseOrientation(t[4])));
            }
            case "remove" -> {
                need(t, 2);
                board = board.withoutVehicle(parseId(t[1]));
            }
            case "save" -> {
                need(t, 2);
                repository.save(t[1], board);
                out.println("Saved as '" + t[1] + "'.");
            }
            case "load" -> {
                need(t, 2);
                board = repository.load(t[1])
                        .orElseThrow(() -> new IllegalArgumentException("No saved board named '" + t[1] + "'"));
            }
            case "list" -> {
                List<String> names = repository.listNames();
                out.println(names.isEmpty() ? "No saved boards." : "Saved boards: " + String.join(", ", names));
            }
            case "delete" -> {
                need(t, 2);
                out.println(repository.delete(t[1]) ? "Deleted." : "No such board.");
            }
            case "import" -> {
                need(t, 2);
                board = BoardLoader.loadFile(Path.of(t[1]));
            }
            case "export" -> {
                need(t, 2);
                BoardLoader.saveFile(board, Path.of(t[1]));
                out.println("Exported to " + t[1]);
            }
            default -> throw new IllegalArgumentException("Unknown command '" + t[0] + "', type 'help'");
        }
    }

    /**
     * Checks the number of words of a command.
     *
     * @param t        the words
     * @param expected required word count
     */
    private static void need(String[] t, int expected) {
        if (t.length != expected) {
            throw new IllegalArgumentException("Wrong number of arguments, type 'help'");
        }
    }

    /**
     * Reads a board dimension.
     *
     * @param s the text
     * @return 1-26
     */
    private static int parseSize(String s) {
        int n = parseNumber(s);
        if (n < 1 || n > 26) {
            throw new IllegalArgumentException("Size must be 1-26");
        }
        return n;
    }

    /**
     * Reads an integer.
     *
     * @param s the text
     * @return the number
     */
    private static int parseNumber(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + s + "' is not a number");
        }
    }

    /**
     * Reads a vehicle letter.
     *
     * @param s the text (one letter)
     * @return the uppercase letter
     */
    private static char parseId(String s) {
        if (s.length() != 1) {
            throw new IllegalArgumentException("Vehicle id must be one letter");
        }
        return Character.toUpperCase(s.charAt(0));
    }

    /**
     * Reads h or v.
     *
     * @param s the text
     * @return the orientation
     */
    private static Orientation parseOrientation(String s) {
        return switch (s.toLowerCase()) {
            case "h" -> Orientation.HORIZONTAL;
            case "v" -> Orientation.VERTICAL;
            default -> throw new IllegalArgumentException("Orientation must be h or v");
        };
    }
}
