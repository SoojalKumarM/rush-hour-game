package rushhour.db;

import java.util.List;
import java.util.Optional;
import rushhour.model.Board;

/**
 * <b>Repository (DAO) pattern</b>: the rest of the program stores and loads boards through this
 * interface and never sees SQL. The JDBC version is one implementation; a file or in-memory version
 * could replace it without touching the game or the user interface.
 */
public interface BoardRepository {

    /**
     * Saves a board under a name; an existing board with the same name is overwritten.
     *
     * @param name  the board's name (1-64 characters)
     * @param board the board
     * @throws IllegalArgumentException if the name is blank/too long or the board does not fit
     * @throws RepositoryException      on database errors
     */
    void save(String name, Board board);

    /**
     * Loads a board.
     *
     * @param name the board's name
     * @return the board or empty if no board has this name
     * @throws RepositoryException on database errors
     */
    Optional<Board> load(String name);

    /**
     * Lists the names of all saved boards.
     *
     * @return names in alphabetical order
     * @throws RepositoryException on database errors
     */
    List<String> listNames();

    /**
     * Deletes a saved board.
     *
     * @param name the board's name
     * @return true if a board was deleted
     * @throws RepositoryException on database errors
     */
    boolean delete(String name);
}
