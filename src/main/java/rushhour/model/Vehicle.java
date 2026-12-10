package rushhour.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A vehicle: a straight, unbroken line of {@value #MIN_LENGTH}-{@value #MAX_LENGTH} cells with a fixed
 * orientation. Vehicles are <em>immutable</em>: "moving" one produces a new Vehicle object.
 *
 * @param id          a letter A-Z; 'A' and 'B' are the hero cars, all others are neutral obstacles
 * @param origin      the top-most / left-most cell of the vehicle
 * @param length      number of cells (2 or 3)
 * @param orientation HORIZONTAL or VERTICAL, never changes
 */
public record Vehicle(char id, Position origin, int length, Orientation orientation) {

    /** Shortest allowed vehicle. */
    public static final int MIN_LENGTH = 2;
    /** Longest allowed vehicle. */
    public static final int MAX_LENGTH = 3;

    /**
     * Validates the vehicle data.
     *
     * @throws IllegalArgumentException if the id is not A-Z, the length is out of range,
     *                                  or the origin is missing / negative
     */
    public Vehicle {
        if (id < 'A' || id > 'Z') {
            throw new IllegalArgumentException("Vehicle id must be a letter A-Z but was '" + id + "'");
        }
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            throw new IllegalArgumentException("Vehicle length must be " + MIN_LENGTH + "-" + MAX_LENGTH
                    + " but was " + length);
        }
        if (origin == null || orientation == null) {
            throw new IllegalArgumentException("origin and orientation are required");
        }
        if (origin.row() < 0 || origin.col() < 0) {
            throw new IllegalArgumentException("origin must not be negative: " + origin);
        }
    }

    /**
     * All cells covered by the vehicle, starting from the origin.
     *
     * @return the cells in order along the vehicle's axis
     */
    public List<Position> cells() {
        List<Position> result = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            result.add(origin.plus(orientation.rowStep() * i, orientation.colStep() * i));
        }
        return result;
    }

    /**
     * Returns a copy of this vehicle slid along its axis. Does NOT check the board; the
     * {@link Board} decides whether a move is legal.
     *
     * @param steps cells to slide; positive = right/down, negative = left/up
     * @return the moved copy
     */
    public Vehicle moved(int steps) {
        return new Vehicle(id, origin.plus(orientation.rowStep() * steps, orientation.colStep() * steps),
                length, orientation);
    }

    /**
     * Whether this is one of the two hero cars.
     *
     * @return true for 'A' and 'B'
     */
    public boolean isHero() {
        return owner().isPresent();
    }

    /**
     * Who owns this vehicle.
     *
     * @return the owning player for hero cars, empty for neutral vehicles
     */
    public Optional<Player> owner() {
        return Player.ownerOfHero(id);
    }

    /**
     * The direction a given signed slide goes for this vehicle.
     *
     * @param steps signed number of cells (non-zero)
     * @return LEFT/RIGHT for horizontal vehicles, UP/DOWN for vertical ones
     */
    public Direction directionOf(int steps) {
        if (orientation == Orientation.HORIZONTAL) {
            return steps > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return steps > 0 ? Direction.DOWN : Direction.UP;
    }
}
