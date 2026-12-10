package rushhour.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import rushhour.io.BoardParser;
import rushhour.io.DefaultBoards;
import rushhour.model.Board;
import rushhour.model.Move;
import rushhour.model.Player;
import rushhour.model.Position;

class NotationAndParserTest {

    private static final Board BOARD = BoardParser.parse("AA.C..\n...C..\n....BB");
    private static final Board OPEN = BoardParser.parse("AA....\n......\n....BB");
    private final Board big = DefaultBoards.standard();

    @Test
    void parsesCellNotation() {
        assertEquals(new Position(2, 2), Notation.parsePosition("c3", big));
        assertEquals(new Position(0, 0), Notation.parsePosition("A1", big));
        assertEquals(new Position(5, 11), Notation.parsePosition("l6", big));
    }

    @Test
    void rejectsBadCells() {
        for (String s : new String[] {"m1", "a0", "a7", "a", "3c", "", "cc", "a-1"}) {
            assertThrows(IllegalArgumentException.class, () -> Notation.parsePosition(s, big), s);
        }
    }

    @Test
    void formatIsInverseOfParse() {
        assertEquals("c3", Notation.format(new Position(2, 2)));
        assertEquals(new Position(5, 11), Notation.parsePosition(Notation.format(new Position(5, 11)), big));
    }

    @Test
    void parsesMoves() {
        assertEquals(new Move('C', 1), MoveCommandParser.parse("C down 1", BOARD, Player.HUMAN));
        assertEquals(new Move('C', 1), MoveCommandParser.parse("c d 1", BOARD, Player.HUMAN));
        assertEquals(new Move('A', -2), MoveCommandParser.parse("A left 2", BOARD, Player.HUMAN));
        assertEquals(new Move('B', -3), MoveCommandParser.parse("  B  LEFT  3 ", BOARD, Player.HUMAN));
        assertEquals(new Move('C', -2), MoveCommandParser.parse("C up 2", BOARD, Player.HUMAN));
    }

    @Test
    void rejectsWrongAxis() {
        assertThrows(IllegalArgumentException.class, () -> MoveCommandParser.parse("C right 1", BOARD, Player.HUMAN));
        assertThrows(IllegalArgumentException.class, () -> MoveCommandParser.parse("A up 1", BOARD, Player.HUMAN));
    }

    @Test
    void rejectsMalformedCommands() {
        for (String s : new String[] {"", "C", "C down", "C down x", "C down 0", "C down -1", "Z left 1",
            "CC left 1", "C sideways 1", "C down 1 2", "exit"}) {
            assertThrows(IllegalArgumentException.class, () -> MoveCommandParser.parse(s, BOARD, Player.HUMAN), s);
        }
    }

    @Test
    void exitCommandWorksOnlyWhenHeroCanLeave() {
        assertEquals(new Move('A', 6), MoveCommandParser.parse("A exit", OPEN, Player.HUMAN));
        assertEquals(new Move('B', -6), MoveCommandParser.parse("b EXIT", OPEN, Player.MACHINE));
        assertThrows(IllegalArgumentException.class, () -> MoveCommandParser.parse("A exit", BOARD, Player.HUMAN));
        assertThrows(IllegalArgumentException.class, () -> MoveCommandParser.parse("B exit", OPEN, Player.HUMAN));
        assertThrows(IllegalArgumentException.class, () -> MoveCommandParser.parse("C exit", BOARD, Player.HUMAN));
    }

    @Test
    void boardPrinterShowsHeaderAndRows() {
        String text = BoardPrinter.render(BoardParser.parse("AA.\n.BB"));
        assertEquals("    a b c\n 1  A A .\n 2  . B B", text);
    }
}
