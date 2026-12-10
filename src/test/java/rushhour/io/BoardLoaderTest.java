package rushhour.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rushhour.model.Board;
import rushhour.model.Player;

class BoardLoaderTest {

    @TempDir
    Path dir;

    @Test
    void defaultBoardIsPlayableAndNotYetWon() {
        Board b = DefaultBoards.standard();
        assertEquals(6, b.rows());
        assertEquals(12, b.cols());
        assertTrue(b.isPlayable());
        assertTrue(b.winner().isEmpty());
        assertTrue(b.exitMove(Player.HUMAN).isEmpty(), "human must not win at once");
        assertTrue(b.exitMove(Player.MACHINE).isEmpty(), "machine must not win at once");
        assertTrue(b.legalMoves(Player.HUMAN).size() > 0);
        assertTrue(b.legalMoves(Player.MACHINE).size() > 0);
        assertTrue(b.vehicle('A').get().origin().row() != b.vehicle('B').get().origin().row(),
                "heroes use separate rows");
    }

    @Test
    void loadsAValidFile() throws IOException {
        Path f = dir.resolve("level.txt");
        Files.writeString(f, "AA....\n......\n....BB\n");
        Board b = BoardLoader.loadOrDefault(f);
        assertEquals(3, b.rows());
        assertEquals(6, b.cols());
    }

    @Test
    void noFileMeansDefaultBoard() {
        assertEquals(DefaultBoards.standard(), BoardLoader.loadOrDefault(null));
    }

    @Test
    void missingFileMeansDefaultBoard() {
        assertEquals(DefaultBoards.standard(), BoardLoader.loadOrDefault(dir.resolve("nope.txt")));
    }

    @Test
    void invalidFileMeansDefaultBoard() throws IOException {
        Path f = dir.resolve("bad.txt");
        Files.writeString(f, "AA..\n...\n");
        assertEquals(DefaultBoards.standard(), BoardLoader.loadOrDefault(f));
    }

    @Test
    void fileWithoutBothHeroesMeansDefaultBoard() throws IOException {
        Path f = dir.resolve("nohero.txt");
        Files.writeString(f, "CC..\n....\n");
        assertEquals(DefaultBoards.standard(), BoardLoader.loadOrDefault(f));
    }

    @Test
    void loadFileThrowsOnMissingFile() {
        assertThrows(IOException.class, () -> BoardLoader.loadFile(dir.resolve("nope.txt")));
    }

    @Test
    void saveThenLoadGivesTheSameBoard() throws IOException {
        Path f = dir.resolve("out.txt");
        Board b = DefaultBoards.standard();
        BoardLoader.saveFile(b, f);
        assertEquals(b, BoardLoader.loadFile(f));
    }
}
