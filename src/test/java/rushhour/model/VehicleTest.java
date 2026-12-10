package rushhour.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VehicleTest {

    private static Vehicle car(char id, int row, int col, int len, Orientation o) {
        return new Vehicle(id, new Position(row, col), len, o);
    }

    @Test
    void horizontalVehicleCoversCellsToTheRight() {
        Vehicle v = car('C', 1, 2, 3, Orientation.HORIZONTAL);
        assertEquals(List.of(new Position(1, 2), new Position(1, 3), new Position(1, 4)), v.cells());
    }

    @Test
    void verticalVehicleCoversCellsDownwards() {
        Vehicle v = car('C', 1, 2, 2, Orientation.VERTICAL);
        assertEquals(List.of(new Position(1, 2), new Position(2, 2)), v.cells());
    }

    @Test
    void movedSlidesAlongTheAxisAndLeavesOriginalUnchanged() {
        Vehicle h = car('C', 1, 2, 2, Orientation.HORIZONTAL);
        assertEquals(new Position(1, 4), h.moved(2).origin());
        assertEquals(new Position(1, 2), h.origin());
        Vehicle v = car('D', 3, 0, 2, Orientation.VERTICAL);
        assertEquals(new Position(2, 0), v.moved(-1).origin());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1, 4, 10})
    void rejectsLengthsOutsideTwoToThree(int length) {
        assertThrows(IllegalArgumentException.class, () -> car('C', 0, 0, length, Orientation.HORIZONTAL));
    }

    @ParameterizedTest
    @ValueSource(chars = {'a', '1', '.', '@', '['})
    void rejectsIdsThatAreNotUppercaseLetters(char id) {
        assertThrows(IllegalArgumentException.class, () -> car(id, 0, 0, 2, Orientation.HORIZONTAL));
    }

    @Test
    void rejectsNegativeOriginAndMissingParts() {
        assertThrows(IllegalArgumentException.class, () -> car('C', -1, 0, 2, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class, () -> car('C', 0, -1, 2, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class, () -> new Vehicle('C', null, 2, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class, () -> new Vehicle('C', new Position(0, 0), 2, null));
    }

    @Test
    void onlyAAndBAreHeroesAndHaveOwners() {
        assertTrue(car('A', 0, 0, 2, Orientation.HORIZONTAL).isHero());
        assertEquals(Player.HUMAN, car('A', 0, 0, 2, Orientation.HORIZONTAL).owner().get());
        assertEquals(Player.MACHINE, car('B', 0, 0, 2, Orientation.HORIZONTAL).owner().get());
        assertFalse(car('C', 0, 0, 2, Orientation.HORIZONTAL).isHero());
        assertTrue(car('C', 0, 0, 2, Orientation.HORIZONTAL).owner().isEmpty());
    }

    @Test
    void directionOfDependsOnOrientationAndSign() {
        Vehicle h = car('C', 0, 0, 2, Orientation.HORIZONTAL);
        Vehicle v = car('D', 0, 0, 2, Orientation.VERTICAL);
        assertEquals(Direction.RIGHT, h.directionOf(3));
        assertEquals(Direction.LEFT, h.directionOf(-3));
        assertEquals(Direction.DOWN, v.directionOf(1));
        assertEquals(Direction.UP, v.directionOf(-1));
    }

    @Test
    void moveWithZeroStepsIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Move('C', 0));
    }

    @Test
    void directionParsingAcceptsLongAndShortFormsOnly() {
        assertEquals(Direction.LEFT, Direction.parse("LEFT"));
        assertEquals(Direction.UP, Direction.parse("u"));
        assertEquals(Direction.DOWN, Direction.parse(" down "));
        assertThrows(IllegalArgumentException.class, () -> Direction.parse("north"));
    }

    @Test
    void playersAreOpponentsWithTheirOwnHeroAndExit() {
        assertEquals(Player.MACHINE, Player.HUMAN.opponent());
        assertEquals(Player.HUMAN, Player.MACHINE.opponent());
        assertEquals(Direction.RIGHT, Player.HUMAN.exitDirection());
        assertEquals(Direction.LEFT, Player.MACHINE.exitDirection());
    }
}
