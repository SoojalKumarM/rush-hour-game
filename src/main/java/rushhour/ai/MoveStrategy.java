package rushhour.ai;

import java.util.Optional;
import rushhour.model.Board;
import rushhour.model.Move;
import rushhour.model.Player;

/**
 * <b>Strategy pattern</b>: "how does the computer choose its move" is hidden behind this interface.
 * {@code Game} only knows the interface, so the algorithm can be exchanged (random today, minimax
 * next semester, a fixed stub in tests) without changing any other class.
 */
@FunctionalInterface
public interface MoveStrategy {

    /**
     * Chooses a move.
     *
     * @param board  the current position
     * @param player the player who must move
     * @return the chosen legal move, or empty if there is none
     */
    Optional<Move> chooseMove(Board board, Player player);
}
