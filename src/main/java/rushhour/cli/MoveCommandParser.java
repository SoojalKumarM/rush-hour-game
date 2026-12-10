package rushhour.cli;

import rushhour.model.Board;
import rushhour.model.Direction;
import rushhour.model.Move;
import rushhour.model.Player;
import rushhour.model.Vehicle;

/**
 * Translates what the human types ("C down 2", "A right 3", "A exit") into a {@link Move}.
 * It checks the syntax and the vehicle's axis; whether the path is free is decided later by the
 * {@link Board}.
 */
public final class MoveCommandParser {

    private MoveCommandParser() {
    }

    /**
     * Parses a move command.
     *
     * @param line   the typed text: {@code <id> <direction> <cells>} or {@code <id> exit}
     * @param board  the current board
     * @param player the player typing (needed for "exit")
     * @return the move
     * @throws IllegalArgumentException if the text is malformed, the vehicle does not exist, the
     *                                  direction does not fit the vehicle, or exit is not possible
     */
    public static Move parse(String line, Board board, Player player) {
        String[] t = line.trim().split("\\s+");
        if (t.length == 0 || t[0].length() != 1) {
            throw new IllegalArgumentException("Type a vehicle letter first, e.g. 'C down 2' or 'A exit'");
        }
        char id = Character.toUpperCase(t[0].charAt(0));
        Vehicle v = board.vehicle(id)
                .orElseThrow(() -> new IllegalArgumentException("There is no vehicle " + id));
        if (t.length == 2 && t[1].equalsIgnoreCase("exit")) {
            return board.exitMove(player).filter(m -> m.vehicleId() == id)
                    .orElseThrow(() -> new IllegalArgumentException("Vehicle " + id + " cannot exit now"));
        }
        if (t.length != 3) {
            throw new IllegalArgumentException("Use: <vehicle> <left|right|up|down> <cells>  or  <vehicle> exit");
        }
        Direction d = Direction.parse(t[1]);
        if (d.axis() != v.orientation()) {
            throw new IllegalArgumentException("Vehicle " + id + " is " + v.orientation().name().toLowerCase()
                    + " and cannot move " + d.name().toLowerCase());
        }
        int n;
        try {
            n = Integer.parseInt(t[2]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + t[2] + "' is not a number of cells");
        }
        if (n < 1) {
            throw new IllegalArgumentException("Cells must be at least 1");
        }
        return new Move(id, d.sign() * n);
    }
}
