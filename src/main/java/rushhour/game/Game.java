package rushhour.game;

import java.util.Optional;
import java.util.logging.Logger;
import rushhour.ai.MoveStrategy;
import rushhour.model.Board;
import rushhour.model.IllegalMoveException;
import rushhour.model.Move;
import rushhour.model.Player;

/**
 * One running game: the current board, whose turn it is, and the move counter.
 * The human always starts. All events are written to the game log.
 *
 * <p>Game only organises <em>turns</em>; the rules themselves are in {@link Board}.
 */
public class Game {

    private static final Logger LOG = Logger.getLogger(Game.class.getName());

    private Board board;
    private Player turn = Player.HUMAN;
    private int moveCount;

    /**
     * Starts a game.
     *
     * @param initial the starting position, must be playable (both hero cars, no winner)
     * @throws IllegalArgumentException if the board is not playable
     */
    public Game(Board initial) {
        if (!initial.isPlayable()) {
            throw new IllegalArgumentException("A game needs a board with hero cars A and B");
        }
        this.board = initial;
        LOG.info("New game started on " + initial.rows() + "x" + initial.cols() + " board:\n" + initial.toText());
    }

    /**
     * The current position.
     *
     * @return the board
     */
    public Board board() {
        return board;
    }

    /**
     * The player who has to move now.
     *
     * @return the current player
     */
    public Player turn() {
        return turn;
    }

    /**
     * Number of moves played so far (both players).
     *
     * @return the move count
     */
    public int moveCount() {
        return moveCount;
    }

    /**
     * The winner of the game.
     *
     * @return the winner or empty while running
     */
    public Optional<Player> winner() {
        return board.winner();
    }

    /**
     * Whether the game has ended.
     *
     * @return true if somebody has won
     */
    public boolean isOver() {
        return board.winner().isPresent();
    }

    /**
     * Plays the human's move.
     *
     * @param move the move
     * @throws IllegalStateException if the game is over or it is not the human's turn
     * @throws IllegalMoveException  if the move is illegal (the game state is not changed)
     */
    public void playHumanMove(Move move) {
        requireTurn(Player.HUMAN);
        play(Player.HUMAN, move);
    }

    /**
     * Lets the machine move using the given strategy. If the strategy finds no move the machine
     * passes.
     *
     * @param strategy decides which move to play
     * @return the move played, or empty if the machine had to pass
     * @throws IllegalStateException if the game is over or it is not the machine's turn
     * @throws IllegalMoveException  if the strategy returned an illegal move
     */
    public Optional<Move> playMachineTurn(MoveStrategy strategy) {
        requireTurn(Player.MACHINE);
        Optional<Move> chosen = strategy.chooseMove(board, Player.MACHINE);
        if (chosen.isEmpty()) {
            LOG.info("MACHINE has no legal move and passes");
            turn = Player.HUMAN;
            return chosen;
        }
        play(Player.MACHINE, chosen.get());
        return chosen;
    }

    /**
     * Checks that the game is running and it is the given player's turn.
     *
     * @param expected the player who wants to move
     */
    private void requireTurn(Player expected) {
        if (isOver()) {
            throw new IllegalStateException("The game is over");
        }
        if (turn != expected) {
            throw new IllegalStateException("It is " + turn + "'s turn, not " + expected + "'s");
        }
    }

    /**
     * Applies a move, updates counters/turn and logs it.
     *
     * @param player the mover
     * @param move   the move
     */
    private void play(Player player, Move move) {
        board = board.apply(player, move);
        moveCount++;
        LOG.info("Move " + moveCount + ": " + player + " played " + move);
        if (board.winner().isPresent()) {
            LOG.info("Game over, winner: " + player + " after " + moveCount + " moves");
        } else {
            turn = player.opponent();
        }
    }
}
