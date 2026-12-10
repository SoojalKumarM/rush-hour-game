package rushhour.cli;

import rushhour.model.Board;
import rushhour.model.Position;

/** Converts between user notation ("c3" = column c, row 3) and {@link Position} (0-based). */
public final class Notation {

    private Notation() {
    }

    /**
     * Reads a cell like "c3". Columns are letters a, b, c... and rows are numbers starting at 1.
     *
     * @param text  the user's text
     * @param board the board the cell must lie on
     * @return the position
     * @throws IllegalArgumentException if the text is malformed or outside the board
     */
    public static Position parsePosition(String text, Board board) {
        String t = text.trim().toLowerCase();
        if (t.length() < 2 || t.charAt(0) < 'a' || t.charAt(0) > 'z') {
            throw new IllegalArgumentException("Cell must look like c3 (column letter, row number): '" + text + "'");
        }
        int col = t.charAt(0) - 'a';
        int row;
        try {
            row = Integer.parseInt(t.substring(1)) - 1;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Cell must look like c3 (column letter, row number): '" + text + "'");
        }
        Position p = new Position(row, col);
        if (!board.inBounds(p)) {
            throw new IllegalArgumentException("Cell " + text + " is outside the board");
        }
        return p;
    }

    /**
     * Formats a position as "c3".
     *
     * @param p the position
     * @return column letter followed by the 1-based row number
     */
    public static String format(Position p) {
        return "" + (char) ('a' + p.col()) + (p.row() + 1);
    }
}
