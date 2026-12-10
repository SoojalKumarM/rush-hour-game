package rushhour.cli;

import rushhour.model.Board;

/** Draws a board as text with column letters and row numbers. */
public final class BoardPrinter {

    private BoardPrinter() {
    }

    /**
     * Renders the board.
     *
     * @param board the board
     * @return a multi-line string, e.g. header "    a b c" then rows " 1  A A ."
     */
    public static String render(Board board) {
        StringBuilder sb = new StringBuilder("    ");
        for (int c = 0; c < board.cols(); c++) {
            sb.append((char) ('a' + c)).append(c < board.cols() - 1 ? " " : "");
        }
        String[] lines = board.toText().split("\n");
        for (int r = 0; r < lines.length; r++) {
            sb.append('\n').append(String.format("%2d  ", r + 1));
            for (int c = 0; c < lines[r].length(); c++) {
                sb.append(lines[r].charAt(c)).append(c < lines[r].length() - 1 ? " " : "");
            }
        }
        return sb.toString();
    }
}
