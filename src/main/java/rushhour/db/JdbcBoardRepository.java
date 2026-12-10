package rushhour.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;
import rushhour.io.BoardParser;
import rushhour.model.Board;

/**
 * Stores boards in a relational database through plain JDBC (tested with the embedded H2 database).
 *
 * <p>Table {@code boards(name PRIMARY KEY, row_count, col_count, layout)}; {@code layout} holds the
 * board text produced by {@link Board#toText()}. Every method opens its own connection with
 * try-with-resources, so connections are always closed. All SQL uses {@link PreparedStatement}
 * with '?' parameters, which prevents SQL injection.
 */
public class JdbcBoardRepository implements BoardRepository {

    private static final Logger LOG = Logger.getLogger(JdbcBoardRepository.class.getName());
    private static final int MAX_NAME = 64;
    private static final int MAX_LAYOUT = 4000;

    private final String url;

    /**
     * Connects to the database and creates the table if it does not exist.
     *
     * @param jdbcUrl for example {@code jdbc:h2:file:./data/rushhour} or {@code jdbc:h2:mem:test}
     * @throws RepositoryException if the database cannot be reached
     */
    public JdbcBoardRepository(String jdbcUrl) {
        this.url = jdbcUrl;
        createSchema();
    }

    /**
     * Opens a new connection.
     *
     * @return the connection (the caller must close it)
     * @throws SQLException if connecting fails
     */
    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    /** Creates the {@code boards} table when needed. */
    private void createSchema() {
        String ddl = "CREATE TABLE IF NOT EXISTS boards ("
                + "name VARCHAR(" + MAX_NAME + ") PRIMARY KEY, "
                + "row_count INT NOT NULL, col_count INT NOT NULL, "
                + "layout VARCHAR(" + MAX_LAYOUT + ") NOT NULL)";
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute(ddl);
        } catch (SQLException e) {
            throw new RepositoryException("Cannot create schema", e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public void save(String name, Board board) {
        checkName(name);
        String layout = board.toText();
        if (layout.length() > MAX_LAYOUT) {
            throw new IllegalArgumentException("Board is too large to store");
        }
        try (Connection c = connect()) {
            int updated;
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE boards SET row_count = ?, col_count = ?, layout = ? WHERE name = ?")) {
                ps.setInt(1, board.rows());
                ps.setInt(2, board.cols());
                ps.setString(3, layout);
                ps.setString(4, name);
                updated = ps.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO boards (name, row_count, col_count, layout) VALUES (?, ?, ?, ?)")) {
                    ps.setString(1, name);
                    ps.setInt(2, board.rows());
                    ps.setInt(3, board.cols());
                    ps.setString(4, layout);
                    ps.executeUpdate();
                }
            }
            LOG.info("Saved board '" + name + "'");
        } catch (SQLException e) {
            throw new RepositoryException("Cannot save board '" + name + "'", e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Board> load(String name) {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("SELECT layout FROM boards WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(BoardParser.parse(rs.getString("layout")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Cannot load board '" + name + "'", e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public List<String> listNames() {
        List<String> names = new ArrayList<>();
        try (Connection c = connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT name FROM boards ORDER BY name")) {
            while (rs.next()) {
                names.add(rs.getString("name"));
            }
            return names;
        } catch (SQLException e) {
            throw new RepositoryException("Cannot list boards", e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean delete(String name) {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM boards WHERE name = ?")) {
            ps.setString(1, name);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositoryException("Cannot delete board '" + name + "'", e);
        }
    }

    /**
     * Validates a board name.
     *
     * @param name the name to check
     * @throws IllegalArgumentException if it is null, blank or longer than 64 characters
     */
    private static void checkName(String name) {
        if (name == null || name.isBlank() || name.length() > MAX_NAME) {
            throw new IllegalArgumentException("Board name must have 1-" + MAX_NAME + " characters");
        }
    }
}
