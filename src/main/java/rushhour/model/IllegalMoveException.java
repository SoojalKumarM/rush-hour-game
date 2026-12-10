package rushhour.model;

/** Thrown when a move breaks the rules (blocked path, wrong turn, game already over...). */
public class IllegalMoveException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message explanation shown to the user
     */
    public IllegalMoveException(String message) {
        super(message);
    }
}
