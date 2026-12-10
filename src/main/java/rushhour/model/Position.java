package rushhour.model;

/**
 * A cell of the board. Coordinates are 0-based: row 0 is the top row, column 0 the leftmost column.
 * (The user interface shows them as letter + number, e.g. "c3".)
 *
 * <p>This is a <em>value object</em>: immutable, and two positions with the same numbers are equal.
 *
 * @param row the 0-based row index
 * @param col the 0-based column index
 */
public record Position(int row, int col) {

    /**
     * Creates a new position shifted by the given offsets.
     *
     * @param dRow rows to add (may be negative)
     * @param dCol columns to add (may be negative)
     * @return the shifted position (this object is not changed)
     */
    public Position plus(int dRow, int dCol) {
        return new Position(row + dRow, col + dCol);
    }
}
