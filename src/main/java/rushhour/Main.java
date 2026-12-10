package rushhour;

import java.nio.file.Path;
import java.util.Scanner;
import rushhour.ai.RandomMoveStrategy;
import rushhour.cli.ConsoleApp;
import rushhour.db.BoardRepository;
import rushhour.db.JdbcBoardRepository;
import rushhour.io.BoardLoader;
import rushhour.model.Board;
import rushhour.util.LogConfig;

/** Program entry point: wires the parts together ("composition root"). */
public final class Main {

    private Main() {
    }

    /**
     * Starts the game. Optional argument: path of a level text file; without a valid file the
     * built-in default board is used.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        LogConfig.init("rush-hour.log");
        Board board = BoardLoader.loadOrDefault(args.length > 0 ? Path.of(args[0]) : null);
        BoardRepository repository = new JdbcBoardRepository("jdbc:h2:file:./data/rushhour");
        new ConsoleApp(new Scanner(System.in), System.out, repository, new RandomMoveStrategy(), board).run();
    }
}
