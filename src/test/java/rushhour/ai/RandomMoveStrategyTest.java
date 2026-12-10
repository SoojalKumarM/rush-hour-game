package rushhour.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;
import rushhour.io.BoardParser;
import rushhour.model.Board;
import rushhour.model.Move;
import rushhour.model.Player;

class RandomMoveStrategyTest {

    /** Machine has exactly 7 legal moves here: C+1, C+2, B-1..B-4 and the exit B-6. */
    private static final Board BOARD = BoardParser.parse("AACC..\n......\n....BB");

    @Test
    void alwaysChoosesALegalMove() {
        RandomMoveStrategy s = new RandomMoveStrategy(new Random(1));
        for (int i = 0; i < 1000; i++) {
            Move m = s.chooseMove(BOARD, Player.MACHINE).get();
            assertTrue(BOARD.legalMoves(Player.MACHINE).contains(m));
        }
    }

    @Test
    void choosesEveryMoveWithRoughlyEqualProbability() {
        RandomMoveStrategy s = new RandomMoveStrategy(new Random(42));
        Map<Move, Integer> counts = new HashMap<>();
        for (int i = 0; i < 7000; i++) {
            counts.merge(s.chooseMove(BOARD, Player.MACHINE).get(), 1, Integer::sum);
        }
        assertEquals(7, counts.size());
        counts.forEach((m, n) -> assertTrue(n > 800 && n < 1200, m + " was chosen " + n + " times"));
    }

    @Test
    void sameSeedGivesSameChoices() {
        RandomMoveStrategy a = new RandomMoveStrategy(new Random(7));
        RandomMoveStrategy b = new RandomMoveStrategy(new Random(7));
        for (int i = 0; i < 50; i++) {
            assertEquals(a.chooseMove(BOARD, Player.MACHINE), b.chooseMove(BOARD, Player.MACHINE));
        }
    }

    @Test
    void returnsEmptyWhenThereIsNoMove() {
        Board won = BoardParser.parse("AA....\n......\n....BB").apply(Player.HUMAN, new Move('A', 6));
        assertEquals(Optional.empty(), new RandomMoveStrategy().chooseMove(won, Player.MACHINE));
    }

    @Test
    void defaultConstructorWorks() {
        assertTrue(new RandomMoveStrategy().chooseMove(BOARD, Player.MACHINE).isPresent());
    }
}
