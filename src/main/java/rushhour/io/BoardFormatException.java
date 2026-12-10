package rushhour.io;

/** Thrown when a board text or file does not follow the board format. */
public class BoardFormatException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what is wrong with the board text
     */
    public BoardFormatException(String message) {
        super(message);
    }
}
