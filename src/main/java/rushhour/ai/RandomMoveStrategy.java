package rushhour.ai;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import rushhour.model.Board;
import rushhour.model.Move;
import rushhour.model.Player;

/**
 * The semester's machine opponent: looks at all states reachable in one turn and picks one with
 * uniform probability. Every legal move leads to a different board, so choosing a move uniformly
 * is the same as choosing a next state uniformly.
 */
public class RandomMoveStrategy implements MoveStrategy {

    private final Random random;

    /** Creates a strategy with an unpredictable random generator. */
    public RandomMoveStrategy() {
        this(new Random());
    }

    /**
     * Creates a strategy with a given generator (a seeded one makes tests repeatable).
     *
     * @param random the source of randomness
     */
    public RandomMoveStrategy(Random random) {
        this.random = random;
    }

    /**
     * Picks one legal move uniformly at random.
     *
     * @param board  the current position
     * @param player the player to move
     * @return the move, or empty if the player has no legal move
     */
    @Override
    public Optional<Move> chooseMove(Board board, Player player) {
        List<Move> moves = board.legalMoves(player);
        if (moves.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(moves.get(random.nextInt(moves.size())));
    }
}
