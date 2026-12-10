package rushhour.model;

/** One of the four sliding directions. */
public enum Direction {
    /** Towards column 0. */
    LEFT,
    /** Towards the last column. */
    RIGHT,
    /** Towards row 0. */
    UP,
    /** Towards the last row. */
    DOWN;

    /**
     * The axis this direction belongs to.
     *
     * @return HORIZONTAL for LEFT/RIGHT, VERTICAL for UP/DOWN
     */
    public Orientation axis() {
        return (this == LEFT || this == RIGHT) ? Orientation.HORIZONTAL : Orientation.VERTICAL;
    }

    /**
     * Sign of the direction along its axis (RIGHT and DOWN are positive).
     *
     * @return +1 or -1
     */
    public int sign() {
        return (this == RIGHT || this == DOWN) ? 1 : -1;
    }

    /**
     * Reads a direction typed by the user: left/l, right/r, up/u, down/d (case-insensitive).
     *
     * @param text the text to read
     * @return the matching direction
     * @throws IllegalArgumentException if the text is not a direction
     */
    public static Direction parse(String text) {
        String t = text.trim().toLowerCase();
        return switch (t) {
            case "left", "l" -> LEFT;
            case "right", "r" -> RIGHT;
            case "up", "u" -> UP;
            case "down", "d" -> DOWN;
            default -> throw new IllegalArgumentException("Unknown direction: '" + text + "'");
        };
    }
}
