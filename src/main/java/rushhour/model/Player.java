package rushhour.model;

import java.util.Optional;

/**
 * The two participants. Each owns one "Hero Car" (identified by a fixed letter on the board)
 * and has one exit side of the board.
 */
public enum Player {
    /** The human: moves first, hero car 'A', exits through the right edge. */
    HUMAN('A', Direction.RIGHT),
    /** The computer: hero car 'B', exits through the left edge. */
    MACHINE('B', Direction.LEFT);

    private final char heroId;
    private final Direction exitDirection;

    Player(char heroId, Direction exitDirection) {
        this.heroId = heroId;
        this.exitDirection = exitDirection;
    }

    /**
     * The id letter of this player's hero car.
     *
     * @return 'A' or 'B'
     */
    public char heroId() {
        return heroId;
    }

    /**
     * The board edge through which this player's hero car must leave.
     *
     * @return RIGHT for the human, LEFT for the machine
     */
    public Direction exitDirection() {
        return exitDirection;
    }

    /**
     * The other player.
     *
     * @return MACHINE if this is HUMAN, otherwise HUMAN
     */
    public Player opponent() {
        return this == HUMAN ? MACHINE : HUMAN;
    }

    /**
     * Finds out who owns a vehicle id.
     *
     * @param vehicleId the vehicle letter
     * @return the owner if it is a hero car, empty for neutral vehicles
     */
    public static Optional<Player> ownerOfHero(char vehicleId) {
        for (Player p : values()) {
            if (p.heroId == vehicleId) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }
}
