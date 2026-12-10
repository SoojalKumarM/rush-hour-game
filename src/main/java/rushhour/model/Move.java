package rushhour.model;

/**
 * A single player action: "slide vehicle X by N cells along its axis".
 * It is an immutable object that describes an action, which is the idea of the
 * <b>Command pattern</b>: moves can be created, stored in lists, logged, compared and
 * executed later via {@link Board#apply(Player, Move)}.
 *
 * @param vehicleId the vehicle to move
 * @param steps     signed cells: positive = right/down, negative = left/up; never 0
 */
public record Move(char vehicleId, int steps) {

    /**
     * Validates the move.
     *
     * @throws IllegalArgumentException if steps is 0
     */
    public Move {
        if (steps == 0) {
            throw new IllegalArgumentException("A move must slide at least one cell");
        }
    }

    /**
     * Short text used in logs, for example {@code C+2} or {@code A+6}.
     *
     * @return vehicle id followed by the signed step count
     */
    @Override
    public String toString() {
        return vehicleId + (steps > 0 ? "+" : "") + steps;
    }
}
