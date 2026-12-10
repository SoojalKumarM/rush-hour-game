package rushhour.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import rushhour.model.Board;
import rushhour.model.Orientation;
import rushhour.model.Position;

class BoardParserTest {

    @Test
    void parsesDimensionsAndVehicles() {
        Board b = BoardParser.parse("AA....\n......\n....BB");
        assertEquals(3, b.rows());
        assertEquals(6, b.cols());
        assertEquals(2, b.vehicles().size());
        assertEquals(new Position(2, 4), b.vehicle('B').get().origin());
    }

    @Test
    void recognisesVerticalVehicles() {
        Board b = BoardParser.parse("C.\nC.");
        assertEquals(Orientation.VERTICAL, b.vehicle('C').get().orientation());
        assertEquals(2, b.vehicle('C').get().length());
    }

    @Test
    void recognisesLengthThree() {
        assertEquals(3, BoardParser.parse("CCC").vehicle('C').get().length());
    }

    @Test
    void ignoresCommentsBlankLinesAndWindowsLineEndings() {
        Board b = BoardParser.parse("# level 1\r\n\r\nAA..\r\n....\r\n");
        assertEquals(2, b.rows());
        assertEquals(4, b.cols());
    }

    @Test
    void rejectsEmptyText() {
        assertThrows(BoardFormatException.class, () -> BoardParser.parse(""));
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("# only a comment"));
    }

    @Test
    void rejectsRaggedRows() {
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("AA..\n..."));
    }

    @Test
    void rejectsIllegalCharacters() {
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("AA.x"));
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("AA.1"));
    }

    @Test
    void rejectsVehiclesWithWrongLength() {
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("C...")); // length 1
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("CCCC")); // length 4
    }

    @Test
    void rejectsBrokenOrBentVehicles() {
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("C.C.")); // gap
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("CC\nC.")); // L shape
    }

    @Test
    void rejectsVerticalHeroCar() {
        assertThrows(BoardFormatException.class, () -> BoardParser.parse("A\nA"));
    }
}
