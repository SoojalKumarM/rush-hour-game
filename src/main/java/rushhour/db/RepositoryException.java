package rushhour.db;

/** Unchecked wrapper for database problems, so callers do not depend on JDBC's SQLException. */
public class RepositoryException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what failed
     * @param cause   the underlying SQL exception
     */
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
