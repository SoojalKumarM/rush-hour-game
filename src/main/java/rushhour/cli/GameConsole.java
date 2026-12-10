package rushhour.cli;

import java.io.PrintStream;
import java.util.Optional;
import java.util.Scanner;
import rushhour.ai.MoveStrategy;
import rushhour.game.Game;
import rushhour.model.Board;
import rushhour.model.IllegalMoveException;
import rushhour.model.Move;
import rushhour.model.Player;
import rushhour.model.Vehicle;

/** The text interface of one game: shows the board, reads the human's moves, runs the machine's turns. */
public class GameConsole {

    private final Scanner in;
    private final PrintStream out;
    private final MoveStrategy machine;

    /**
     * Creates the console.
     *
     * @param in      where commands are read from
     * @param out     where output is written
     * @param machine the opponent's strategy
     */
    public GameConsole(Scanner in, PrintStream out, MoveStrategy machine) {
        this.in = in;
        this.out = out;
        this.machine = machine;
    }

    /**
     * Plays one game to the end (or until the user types quit).
     *
     * @param start the starting board, must be playable
     */
    public void run(Board start) {
        Game game = new Game(start);
        out.println("You are A (exit: right edge). The machine is B (exit: left edge). Type 'help' for commands.");
        while (!game.isOver()) {
            out.println(BoardPrinter.render(game.board()));
            if (game.turn() == Player.HUMAN) {
                out.print("Your move> ");
                out.flush();
                if (!in.hasNextLine()) {
                    return;
                }
                String line = in.nextLine().trim();
                if (line.equalsIgnoreCase("quit")) {
                    out.println("Game abandoned.");
                    return;
                }
                if (line.equalsIgnoreCase("help")) {
                    out.println("Examples: 'C down 2', 'A right 3', 'A exit'. Directions: left right up down. 'quit' abandons.");
                    continue;
                }
                try {
                    game.playHumanMove(MoveCommandParser.parse(line, game.board(), Player.HUMAN));
                } catch (IllegalArgumentException | IllegalMoveException e) {
                    out.println("Invalid: " + e.getMessage());
                }
            } else {
                Board before = game.board();
                Optional<Move> played = game.playMachineTurn(machine);
                out.println(played.map(m -> "Machine plays " + describe(before, m))
                        .orElse("Machine has no move and passes"));
            }
        }
        out.println(BoardPrinter.render(game.board()));
        out.println(game.winner().get() == Player.HUMAN ? "You win!" : "The machine wins!");
    }

    /**
     * Describes a move in words, e.g. "C down 2".
     *
     * @param board the board before the move
     * @param m     the move
     * @return the description
     */
    private static String describe(Board board, Move m) {
        Vehicle v = board.vehicle(m.vehicleId()).orElseThrow();
        return m.vehicleId() + " " + v.directionOf(m.steps()).name().toLowerCase() + " " + Math.abs(m.steps());
    }
}
