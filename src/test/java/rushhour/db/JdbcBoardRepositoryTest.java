package rushhour.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import rushhour.io.BoardParser;
import rushhour.io.DefaultBoards;
import rushhour.model.Board;

class JdbcBoardRepositoryTest {

    private BoardRepository repo;

    @BeforeEach
    void freshInMemoryDatabase() {
        repo = new JdbcBoardRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    @Test
    void savedBoardCanBeLoadedAndIsEqual() {
        Board b = DefaultBoards.standard();
        repo.save("level1", b);
        assertEquals(b, repo.load("level1").get());
    }

    @Test
    void loadingAnUnknownNameGivesEmpty() {
        assertTrue(repo.load("missing").isEmpty());
    }

    @Test
    void savingTwiceOverwrites() {
        repo.save("x", BoardParser.parse("AA..\n..BB"));
        Board second = BoardParser.parse("AA...\n...BB");
        repo.save("x", second);
        assertEquals(second, repo.load("x").get());
        assertEquals(1, repo.listNames().size());
    }

    @Test
    void listNamesIsSorted() {
        repo.save("b", DefaultBoards.standard());
        repo.save("a", DefaultBoards.standard());
        assertEquals(List.of("a", "b"), repo.listNames());
    }

    @Test
    void deleteRemovesOnce() {
        repo.save("x", DefaultBoards.standard());
        assertTrue(repo.delete("x"));
        assertFalse(repo.delete("x"));
        assertTrue(repo.load("x").isEmpty());
    }

    @Test
    void rejectsBadNames() {
        Board b = DefaultBoards.standard();
        assertThrows(IllegalArgumentException.class, () -> repo.save("", b));
        assertThrows(IllegalArgumentException.class, () -> repo.save("   ", b));
        assertThrows(IllegalArgumentException.class, () -> repo.save(null, b));
        assertThrows(IllegalArgumentException.class, () -> repo.save("x".repeat(65), b));
    }

    @Test
    void namesWithSqlCharactersAreStoredSafely() {
        String evil = "x'; DROP TABLE boards; --";
        repo.save(evil, DefaultBoards.standard());
        assertTrue(repo.load(evil).isPresent());
        assertEquals(1, repo.listNames().size());
    }
}
