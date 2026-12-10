package rushhour.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import rushhour.io.BoardParser;
import rushhour.model.Board;
import rushhour.model.IllegalMoveException;
import rushhour.model.Move;
import rushhour.model.Player;

class GameTest {

    private static Game newGame() {
        return new Game(BoardParser.parse("AA....\n......\n....BB"));
    }

    @Test
    void humanMovesFirst() {
        assertEquals(Player.HUMAN, newGame().turn());
        assertEquals(0, newGame().moveCount());
        assertFalse(newGame().isOver());
    }

    @Test
    void turnsAlternate() {
        Game g = newGame();
        g.playHumanMove(new Move('A', 1));
        assertEquals(Player.MACHINE, g.turn());
        assertEquals(1, g.moveCount());
        Optional<Move> played = g.playMachineTurn((b, p) -> Optional.of(new Move('B', -1)));
        assertEquals(new Move('B', -1), played.get());
        assertEquals(Player.HUMAN, g.turn());
        assertEquals(2, g.moveCount());
    }

    @Test
    void illegalMoveChangesNothing() {
        Game g = newGame();
        Board before = g.board();
        assertThrows(IllegalMoveException.class, () -> g.playHumanMove(new Move('A', 5)));
        assertEquals(Player.HUMAN, g.turn());
        assertEquals(0, g.moveCount());
        assertEquals(before, g.board());
    }

    @Test
    void cannotMoveOutOfTurn() {
        Game g = newGame();
        assertThrows(IllegalStateException.class, () -> g.playMachineTurn((b, p) -> Optional.empty()));
        g.playHumanMove(new Move('A', 1));
        assertThrows(IllegalStateException.class, () -> g.playHumanMove(new Move('A', 1)));
    }

    @Test
    void humanWinsByExiting() {
        Game g = newGame();
        g.playHumanMove(new Move('A', 6));
        assertTrue(g.isOver());
        assertEquals(Player.HUMAN, g.winner().get());
    }

    @Test
    void machineWinsByExiting() {
        Game g = newGame();
        g.playHumanMove(new Move('A', 1));
        g.playMachineTurn((b, p) -> Optional.of(new Move('B', -6)));
        assertTrue(g.isOver());
        assertEquals(Player.MACHINE, g.winner().get());
    }

    @Test
    void nobodyMovesAfterTheGameIsOver() {
        Game g = newGame();
        g.playHumanMove(new Move('A', 6));
        assertThrows(IllegalStateException.class, () -> g.playHumanMove(new Move('B', -1)));
        assertThrows(IllegalStateException.class, () -> g.playMachineTurn((b, p) -> Optional.empty()));
    }

    @Test
    void machinePassesWhenStrategyFindsNoMove() {
        Game g = newGame();
        g.playHumanMove(new Move('A', 1));
        assertTrue(g.playMachineTurn((b, p) -> Optional.empty()).isEmpty());
        assertEquals(Player.HUMAN, g.turn());
        assertEquals(1, g.moveCount());
    }

    @Test
    void illegalStrategyMoveIsRejected() {
        Game g = newGame();
        g.playHumanMove(new Move('A', 1));
        assertThrows(IllegalMoveException.class, () -> g.playMachineTurn((b, p) -> Optional.of(new Move('B', 3))));
    }

    @Test
    void unplayableBoardIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Game(Board.empty(3, 3)));
    }
}
