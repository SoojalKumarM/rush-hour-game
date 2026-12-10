package rushhour.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import rushhour.model.Board;

/** Reads and writes board files (plain .txt in the {@link BoardParser} format). */
public final class BoardLoader {

    private static final Logger LOG = Logger.getLogger(BoardLoader.class.getName());

    private BoardLoader() {
    }

    /**
     * Reads a board from a text file.
     *
     * @param path the file
     * @return the board
     * @throws IOException          if the file cannot be read
     * @throws BoardFormatException if the content is not a valid board
     */
    public static Board loadFile(Path path) throws IOException {
        return BoardParser.parse(Files.readString(path));
    }

    /**
     * Reads a playable board from a file; if there is no file, it cannot be read, is invalid or has no
     * two hero cars, the hard-coded default board is returned instead.
     *
     * @param path the file, may be null
     * @return the loaded board or {@link DefaultBoards#standard()}
     */
    public static Board loadOrDefault(Path path) {
        if (path == null) {
            return DefaultBoards.standard();
        }
        try {
            Board board = loadFile(path);
            if (board.isPlayable()) {
                LOG.info("Loaded board from " + path);
                return board;
            }
            LOG.warning("Board in " + path + " has no hero cars A and B, using default board");
        } catch (IOException | IllegalArgumentException e) {
            LOG.warning("Cannot use board file " + path + " (" + e.getMessage() + "), using default board");
        }
        return DefaultBoards.standard();
    }

    /**
     * Writes a board to a text file.
     *
     * @param board the board
     * @param path  the target file (overwritten)
     * @throws IOException if writing fails
     */
    public static void saveFile(Board board, Path path) throws IOException {
        Files.writeString(path, board.toText() + System.lineSeparator());
    }
}
