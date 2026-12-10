package rushhour.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import rushhour.io.BoardParser;

class BoardTest {

    /** 3x6, both heroes with a free path to their exit. */
    private static Board open() {
        return BoardParser.parse("AA....\n......\n....BB");
    }

    /** 3x6, vertical car C in column d, free cell below it. */
    private static Board withVerticalCar() {
        return BoardParser.parse("AA.C..\n...C..\n....BB");
    }

    private static Vehicle car(char id, int row, int col, int len, Orientation o) {
        return new Vehicle(id, new Position(row, col), len, o);
    }

    // ---------- construction rules ----------

    @Test
    void rejectsBoardsSmallerThanOneByOne() {
        assertThrows(IllegalArgumentException.class, () -> Board.empty(0, 3));
        assertThrows(IllegalArgumentException.class, () -> Board.empty(3, 0));
    }

    @Test
    void rejectsOverlappingVehicles() {
        Board b = Board.empty(3, 3).withVehicle(car('C', 0, 0, 2, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class,
                () -> b.withVehicle(car('D', 0, 1, 2, Orientation.VERTICAL)));
    }

    @Test
    void rejectsVehicleLeavingTheGrid() {
        assertThrows(IllegalArgumentException.class,
                () -> Board.empty(3, 3).withVehicle(car('C', 0, 2, 2, Orientation.HORIZONTAL)));
        assertThrows(IllegalArgumentException.class,
                () -> Board.empty(3, 3).withVehicle(car('C', 2, 0, 2, Orientation.VERTICAL)));
    }

    @Test
    void rejectsDuplicateIds() {
        Board b = Board.empty(4, 4).withVehicle(car('C', 0, 0, 2, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class, () -> b.withVehicle(car('C', 2, 0, 2, Orientation.HORIZONTAL)));
        assertThrows(IllegalArgumentException.class, () -> Board.of(4, 4,
                List.of(car('C', 0, 0, 2, Orientation.HORIZONTAL), car('C', 2, 0, 2, Orientation.HORIZONTAL))));
    }

    @Test
    void heroCarsMustBeHorizontal() {
        assertThrows(IllegalArgumentException.class,
                () -> Board.empty(4, 4).withVehicle(car('A', 0, 0, 2, Orientation.VERTICAL)));
        assertThrows(IllegalArgumentException.class,
                () -> Board.empty(4, 4).withVehicle(car('B', 0, 0, 2, Orientation.VERTICAL)));
    }

    @Test
    void withoutVehicleRemovesOnlyThatVehicle() {
        Board b = open().withoutVehicle('B');
        assertTrue(b.vehicle('B').isEmpty());
        assertTrue(b.vehicle('A').isPresent());
        assertThrows(IllegalArgumentException.class, () -> b.withoutVehicle('B'));
    }

    @Test
    void isPlayableNeedsBothHeroes() {
        assertTrue(open().isPlayable());
        assertFalse(Board.empty(3, 6).isPlayable());
        assertFalse(open().withoutVehicle('B').isPlayable());
        assertFalse(open().withoutVehicle('A').isPlayable());
    }

    @Test
    void vehicleAtFindsVehiclesAndHandlesEmptyAndOutsideCells() {
        Board b = open();
        assertEquals('A', b.vehicleAt(new Position(0, 1)).get().id());
        assertTrue(b.vehicleAt(new Position(1, 1)).isEmpty());
        assertTrue(b.vehicleAt(new Position(-1, 0)).isEmpty());
        assertTrue(b.vehicleAt(new Position(0, 6)).isEmpty());
    }

    // ---------- free space ----------

    @Test
    void maxSlideCountsFreeCellsInBothDirections() {
        Board b = withVerticalCar();
        assertEquals(1, b.maxSlide('A', 1));
        assertEquals(0, b.maxSlide('A', -1));
        assertEquals(1, b.maxSlide('C', 1));
        assertEquals(0, b.maxSlide('C', -1));
        assertEquals(4, b.maxSlide('B', -1));
        assertEquals(0, b.maxSlide('B', 1));
        assertThrows(IllegalArgumentException.class, () -> b.maxSlide('Z', 1));
    }

    // ---------- legal move generation ----------

    @Test
    void humanLegalMovesOnBoardWithVerticalCar() {
        List<Move> moves = withVerticalCar().legalMoves(Player.HUMAN);
        assertEquals(6, moves.size()); // C:1  A:1  B:4 (no exit available)
        assertTrue(moves.contains(new Move('C', 1)));
        assertTrue(moves.contains(new Move('A', 1)));
        assertTrue(moves.contains(new Move('B', -4)));
        assertFalse(moves.contains(new Move('C', -1)));
    }

    @Test
    void machineAlsoGetsItsExitMove() {
        List<Move> moves = withVerticalCar().legalMoves(Player.MACHINE);
        assertEquals(7, moves.size());
        assertTrue(moves.contains(new Move('B', -6)));
    }

    @Test
    void humanOnOpenBoardHasSlidesPlusExit() {
        List<Move> moves = open().legalMoves(Player.HUMAN);
        assertEquals(9, moves.size()); // A: +1..+4 and exit +6, B: -1..-4
        assertTrue(moves.contains(new Move('A', 6)));
        assertFalse(moves.contains(new Move('B', -6)));
    }

    @Test
    void machineOnOpenBoardHasSlidesPlusExit() {
        List<Move> moves = open().legalMoves(Player.MACHINE);
        assertEquals(9, moves.size());
        assertTrue(moves.contains(new Move('B', -6)));
        assertFalse(moves.contains(new Move('A', 6)));
    }

    @Test
    void playersMayMoveTheOpponentsHeroCar() {
        assertTrue(open().legalMoves(Player.HUMAN).contains(new Move('B', -2)));
        assertTrue(open().legalMoves(Player.MACHINE).contains(new Move('A', 2)));
    }

    @Test
    void noExitWhenSomethingBlocksThePath() {
        Board blocked = BoardParser.parse("AACC..\n......\n....BB");
        assertTrue(blocked.exitMove(Player.HUMAN).isEmpty());
        assertTrue(blocked.exitMove(Player.MACHINE).isPresent());
        assertTrue(blocked.legalMoves(Player.HUMAN).stream().noneMatch(m -> m.vehicleId() == 'A'));
    }

    @Test
    void exitMoveIsEmptyWithoutHeroCar() {
        assertTrue(Board.empty(3, 3).exitMove(Player.HUMAN).isEmpty());
    }

    // ---------- applying moves ----------

    @Test
    void slidingMovesTheVehicleAndLeavesTheOldBoardUntouched() {
        Board before = open();
        Board after = before.apply(Player.HUMAN, new Move('A', 3));
        assertEquals(new Position(0, 3), after.vehicle('A').get().origin());
        assertEquals(new Position(0, 0), before.vehicle('A').get().origin());
        assertTrue(after.winner().isEmpty());
    }

    @Test
    void verticalVehicleSlidesDown() {
        Board after = withVerticalCar().apply(Player.HUMAN, new Move('C', 1));
        assertEquals(new Position(1, 3), after.vehicle('C').get().origin());
    }

    @Test
    void cannotSlideBackwardsIntoTheWall() {
        assertThrows(IllegalMoveException.class, () -> withVerticalCar().apply(Player.HUMAN, new Move('C', -1)));
        assertThrows(IllegalMoveException.class, () -> open().apply(Player.HUMAN, new Move('A', -1)));
    }

    @Test
    void cannotJumpOverOrIntoOtherVehicles() {
        Board b = BoardParser.parse("AACC..\n......\n....BB");
        assertThrows(IllegalMoveException.class, () -> b.apply(Player.HUMAN, new Move('A', 1)));
        assertThrows(IllegalMoveException.class, () -> b.apply(Player.HUMAN, new Move('C', 3)));
        assertEquals(new Position(0, 4), b.apply(Player.HUMAN, new Move('C', 2)).vehicle('C').get().origin());
    }

    @Test
    void unknownVehicleIsIllegal() {
        assertThrows(IllegalMoveException.class, () -> open().apply(Player.HUMAN, new Move('Z', 1)));
    }

    @Test
    void humanExitMakesHumanWinAndRemovesTheHeroCar() {
        Board after = open().apply(Player.HUMAN, new Move('A', 6));
        assertEquals(Player.HUMAN, after.winner().get());
        assertTrue(after.vehicle('A').isEmpty());
        assertTrue(after.vehicle('B').isPresent());
    }

    @Test
    void machineExitMakesMachineWin() {
        Board after = open().apply(Player.MACHINE, new Move('B', -6));
        assertEquals(Player.MACHINE, after.winner().get());
    }

    @Test
    void exitFromTheMiddleOfTheRowNeedsTheRightStepCount() {
        Board moved = open().apply(Player.HUMAN, new Move('A', 2)); // A now at column 2..3
        assertEquals(4, moved.exitMove(Player.HUMAN).get().steps());
        assertEquals(Player.HUMAN, moved.apply(Player.HUMAN, new Move('A', 4)).winner().get());
    }

    @Test
    void partialExitIsNotAllowed() {
        assertThrows(IllegalMoveException.class, () -> open().apply(Player.HUMAN, new Move('A', 5)));
        assertThrows(IllegalMoveException.class, () -> open().apply(Player.HUMAN, new Move('A', 7)));
    }

    @Test
    void aPlayerCannotMakeTheOpponentsExit() {
        assertThrows(IllegalMoveException.class, () -> open().apply(Player.HUMAN, new Move('B', -6)));
        assertThrows(IllegalMoveException.class, () -> open().apply(Player.MACHINE, new Move('A', 6)));
    }

    @Test
    void heroCannotExitThroughTheWrongEdge() {
        Board b = open().apply(Player.HUMAN, new Move('A', 4));
        assertThrows(IllegalMoveException.class, () -> b.apply(Player.HUMAN, new Move('A', -6)));
    }

    @Test
    void afterAWinNoMoreMovesExist() {
        Board won = open().apply(Player.HUMAN, new Move('A', 6));
        assertTrue(won.legalMoves(Player.MACHINE).isEmpty());
        assertTrue(won.legalMoves(Player.HUMAN).isEmpty());
        assertThrows(IllegalMoveException.class, () -> won.apply(Player.MACHINE, new Move('B', -1)));
    }

    // ---------- text form & equality ----------

    @Test
    void textRoundTripGivesAnEqualBoard() {
        Board b = withVerticalCar();
        assertEquals("AA.C..\n...C..\n....BB", b.toText());
        assertEquals(b, BoardParser.parse(b.toText()));
        assertEquals(b.hashCode(), BoardParser.parse(b.toText()).hashCode());
    }

    @Test
    void differentPositionsAreNotEqual() {
        assertFalse(open().equals(open().apply(Player.HUMAN, new Move('A', 1))));
    }
}
