package rushhour.io;

import rushhour.model.Board;

/** The built-in board used when no valid level file is given. */
public final class DefaultBoards {

    /** The default 6x12 level as text (A = human hero, exits right; B = machine hero, exits left). */
    public static final String STANDARD_TEXT = String.join("\n",
            "..C....D..E.",
            "..C....D..E.",
            "AA.F...D..GG",
            "...F..HH....",
            ".I....J..KBB",
            ".I....J..K..");

    private DefaultBoards() {
    }

    /**
     * Builds the default board.
     *
     * @return the 6x12 default level
     */
    public static Board standard() {
        return BoardParser.parse(STANDARD_TEXT);
    }
}
