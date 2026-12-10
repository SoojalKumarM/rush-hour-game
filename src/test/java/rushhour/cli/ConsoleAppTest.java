package rushhour.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Random;
import java.util.Scanner;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import rushhour.ai.RandomMoveStrategy;
import rushhour.db.BoardRepository;
import rushhour.db.JdbcBoardRepository;
import rushhour.io.BoardParser;
import rushhour.io.DefaultBoards;
import rushhour.model.Board;

/** End-to-end tests: scripted keyboard input in, console text out. */
class ConsoleAppTest {

    private BoardRepository repo;

    @BeforeEach
    void setUp() {
        repo = new JdbcBoardRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    private String run(String script, Board start) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new ConsoleApp(new Scanner(script), new PrintStream(bytes), repo,
                new RandomMoveStrategy(new Random(1)), start).run();
        return bytes.toString();
    }

    @Test
    void humanCanWinInOneMove() {
        String out = run("play\nA exit\nquit\n", BoardParser.parse("AA....\n......\n....BB"));
        assertTrue(out.contains("You win!"));
    }

    @Test
    void invalidInputIsReportedAndGameContinues() {
        String out = run("play\nbanana\nC up 1\nquit\nquit\n", BoardParser.parse("AA.C..\n...C..\n....BB"));
        assertTrue(out.contains("Invalid:"));
        assertTrue(out.contains("Game abandoned."));
        assertTrue(out.contains("Bye!"));
    }

    @Test
    void machineAnswersAfterAHumanMove() {
        String out = run("play\nA right 1\nquit\nquit\n", BoardParser.parse("AA....\n......\n....BB"));
        assertTrue(out.contains("Machine plays") || out.contains("The machine wins!"));
    }

    @Test
    void playingAnUnplayableBoardIsRefused() {
        String out = run("edit\nnew 3 3\ndone\nplay\nquit\n", DefaultBoards.standard());
        assertTrue(out.contains("needs hero cars"));
    }

    @Test
    void editBuildSaveAndPlay() {
        String script = String.join("\n", "edit", "new 3 6", "add A a1 2 h", "add B e3 2 h", "save mine", "done",
                "play", "A exit", "quit", "");
        String out = run(script, DefaultBoards.standard());
        assertTrue(out.contains("Saved as 'mine'."));
        assertTrue(out.contains("You win!"));
        assertEquals("AA....\n......\n....BB", repo.load("mine").get().toText());
    }

    @Test
    void editorReportsErrorsAndCancelKeepsOldBoard() {
        String script = String.join("\n", "edit", "add C z9 2 h", "add C a1 2 x", "bogus", "remove Q", "cancel",
                "show", "quit", "");
        String out = run(script, DefaultBoards.standard());
        assertTrue(out.contains("Error:"));
        assertTrue(out.contains(" 3  A A . F"), "default board must still be current after cancel");
    }

    @Test
    void editorLoadAndListUseTheDatabase() {
        repo.save("saved", BoardParser.parse("AA....\n......\n....BB"));
        String script = String.join("\n", "edit", "list", "load saved", "done", "play", "A exit", "quit", "");
        String out = run(script, DefaultBoards.standard());
        assertTrue(out.contains("Saved boards: saved"));
        assertTrue(out.contains("You win!"));
    }
}
