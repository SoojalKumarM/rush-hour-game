# Defense guide: Two-player Rush Hour

Read this top to bottom twice, then open the code next to it and follow every claim.
The professor says "if you do not know your own program, the points are 0", so the goal of this guide is
that **you can explain every class in your own words**. Everything below matches the code in this project.

> Tip: before the defense, change something small yourself (e.g. make the machine's exit the top edge,
> or add a vehicle length 4) and run the tests. Nothing proves you know the code better.

---

## 0. The 60-second pitch (say this first)

"My project is a command-line two-player Rush Hour on an N x M board. The human controls hero car A and exits
right, the machine controls hero car B and exits left. Either player may slide any vehicle, any number of free
cells. The machine looks at all legal moves and picks one uniformly at random.

All rules live in one immutable class, `Board`. `Game` only handles turns and logging. The machine's decision is
behind a `MoveStrategy` interface, the database is behind a `BoardRepository` interface, and moves are
`Move` command objects. Boards are saved through JDBC into an embedded H2 SQL database. I have 96 JUnit tests for
the business logic, Javadoc on every method, logging with `java.util.logging`, and the project is built with Maven
and versioned with Git."

---

## 1. Grading map (60 points) and where to point in the code

| Points | Requirement | Where it is | Section |
|---|---|---|---|
| 5 | Git and Maven | `pom.xml`, `.gitignore`, your commit history | 9 |
| 20 | Quality of OO (objects, methods) | `model/`, `game/`, `ai/`, `db/`, `cli/` | 4, 5 |
| 10 | Correct game play | `Board.legalMoves/apply`, `Game`, `GameConsole` | 3, 10 |
| 15 | Tested correctness | `src/test/java/...` (96 tests) | 7 |
| 5 | Saving into relational DB | `JdbcBoardRepository` | 8 |
| 5 | 2-3 design patterns | Strategy, Repository, Command (+ bonus) | 6 |

Other requirements from the task text and how they are met:

| Requirement | How |
|---|---|
| Command interface | `ConsoleApp`, `GameConsole`, `BoardEditor` (text commands) |
| Board editor | `BoardEditor`: new/add/remove/save/load/import/export |
| Level from file, else hard-coded default | `BoardLoader.loadOrDefault` + `DefaultBoards` |
| Machine picks a random move | `RandomMoveStrategy` |
| Human moves first | `Game.turn = HUMAN` at start |
| Logging for games | `java.util.logging`, file `rush-hour.log` (`LogConfig`, `Game`) |
| JavaDoc for each method | every method has `/** ... */`; `mvn javadoc:javadoc` |
| Exhaustive tests for business logic | `BoardTest` (30 tests) etc. |

---

## 2. Big picture

```
                 +-------------+
   keyboard ---> |  cli        |  ConsoleApp -> GameConsole / BoardEditor
                 +------+------+
                        |
        +---------------+----------------+
        v               v                v
  +-----------+   +-----------+    +--------------+
  | game      |   | db        |    | io           |
  | Game      |   | Board-    |    | BoardParser  |
  | (turns)   |   | Repository|    | BoardLoader  |
  +-----+-----+   | (JDBC/H2) |    | DefaultBoards|
        |         +-----+-----+    +------+-------+
        v               |                 |
  +-----------+         +--------+--------+
  | ai        |                  v
  | MoveStra- |            +-----------+
  | tegy      |----------> | model     |   Board, Vehicle, Move, Position,
  +-----------+            | (RULES)   |   Player, Direction, Orientation
                           +-----------+
```

Rule of thumb you can say: **"model knows nothing about the console, the database or the AI. Everything else
depends on model, never the other way round."** (One exception to double-check: `game.Game` uses `ai.MoveStrategy`
as a parameter, and `ai` uses `model`, so there is no cycle.)

### One turn, step by step (know this by heart)

1. `GameConsole.run` prints the board and reads `C down 2`.
2. `MoveCommandParser.parse` turns the text into `new Move('C', +2)` (down = positive). It checks the vehicle
   exists and that the direction fits its axis (a horizontal car cannot go up).
3. `Game.playHumanMove(move)` checks the game is running and it is the human's turn.
4. `Board.apply(HUMAN, move)` checks `legalMoves(HUMAN).contains(move)`. If not, `IllegalMoveException`.
5. If legal it returns a **new** `Board`. The old board is untouched (immutability).
6. `Game` replaces its board, increments the counter, logs "Move 5: HUMAN played C+2", switches turn.
7. Machine's turn: `Game.playMachineTurn(strategy)` -> `RandomMoveStrategy.chooseMove` -> picks a random element
   of `board.legalMoves(MACHINE)` -> same steps 4-6.
8. If a move was a hero exit, `Board` sets `winner`, `Game.isOver()` becomes true, the loop ends.

---

## 3. The rules and how the code encodes them

* **Vehicles** (`Vehicle`): id letter A-Z, `origin` (top-left cell), `length` 2-3, `orientation`. A, B are heroes.
  `cells()` computes the covered cells from origin + orientation, so a vehicle can never be "bent".
* **Sliding by any number of cells**: `Board.maxSlide(id, sign)` counts free cells ahead of the vehicle; then
  `legalMoves` creates `Move(id, 1..k)` and `Move(id, -1..-k)`. A vehicle cannot jump because the count stops at
  the first occupied cell.
* **Moves are signed**: positive = right/down, negative = left/up.
* **Exit**: a hero may leave only through its owner's edge (human: right, machine: left) and only if the whole path
  to that edge is free. The exit move is a normal `Move` with a large step count: for A at column c on a board
  with M columns, `steps = M - c` (the car is then completely outside). `exitMove(player)` builds it.
  When applied, the vehicle is removed and `winner = mover`.
* **Who may do the exit**: only the owner (`exitSteps` checks `v.owner() == mover`). Moving the opponent's hero car
  along the row is allowed, but only its owner can make it exit. (This is my interpretation of the task text;
  mention it as a design decision. It is a one-line change if the professor wants a different rule.)
* **Human first**: `Game` initialises `turn = HUMAN`.
* **Machine**: all legal moves of both heroes and neutral cars, one chosen uniformly.
  Different moves always produce different boards, so uniform over moves = uniform over next states.
* **Pass**: if a player has no legal move, the machine passes (`Game.playMachineTurn` returns empty). It basically
  never happens, but it avoids a crash.

---

## 4. Class-by-class walkthrough (what each class is for)

### model
| Class | Kind | One-sentence explanation |
|---|---|---|
| `Position` | record | An immutable (row, col). Records give constructor, getters, `equals`, `hashCode` for free. |
| `Orientation` | enum | HORIZONTAL / VERTICAL; knows its step vector (`rowStep`, `colStep`). |
| `Direction` | enum | LEFT/RIGHT/UP/DOWN; `axis()`, `sign()`, `parse("l")`. |
| `Player` | enum | HUMAN (hero A, exit RIGHT) and MACHINE (hero B, exit LEFT). Carries data in the enum. |
| `Vehicle` | record | Validates in its *compact constructor*; `cells()`, `moved(steps)` returns a new vehicle. |
| `Move` | record | "slide vehicle X by N". The Command object. `steps != 0` enforced. |
| `IllegalMoveException` | exception | Unchecked; thrown when a move breaks the rules. |
| `Board` | final class | **The heart.** Holds rows, cols, vehicles (sorted map), winner, a char grid. Immutable. |

**Why `Board` is immutable**: generating all successor states for the machine, testing in isolation and keeping
history become trivial: `apply` returns a new board, nothing needs undo, no hidden state changes.

**How `Board` stays valid**: the *private constructor* validates everything (bounds, overlaps, hero horizontal)
and fills a `char[][] grid`. Because every change goes through that constructor, an invalid Board can never exist.
That is **encapsulation** + **class invariant**.

### game
`Game`: current board, whose turn, move count, logging. No rules inside; it delegates to `Board`.

### ai
`MoveStrategy` (interface, one method), `RandomMoveStrategy` (implementation, takes a `Random` in the constructor).

### io
`BoardParser` (text -> Board, with detailed error messages), `BoardLoader` (file -> Board, with fallback to default),
`DefaultBoards` (the hard-coded level), `BoardFormatException`.

### db
`BoardRepository` (interface), `JdbcBoardRepository` (H2 via JDBC), `RepositoryException` (wraps `SQLException`).

### cli
`ConsoleApp` (main menu), `GameConsole` (play loop), `BoardEditor` (editor loop), `MoveCommandParser` (typed text ->
Move), `Notation` ("c3" <-> Position), `BoardPrinter` (draws board). The Scanner and PrintStream are *injected*,
so tests can feed scripted input and read the output.

### Main
The "composition root": creates the log, loads the board, creates the repository and strategy, wires them into
`ConsoleApp`. Nothing else creates those objects (so swapping an implementation is a one-line change here).

---

## 5. OO quality: which concepts to name (20 points)

Use these words and point to a concrete example each time:

| Concept | Example in this project |
|---|---|
| **Encapsulation** | `Board` fields are private; the only way to change a board is through methods that return a *new* validated board. `char[][] grid` is never exposed. |
| **Immutability** | `Board`, `Vehicle`, `Move`, `Position` never change after creation. |
| **Abstraction / interfaces** | `MoveStrategy`, `BoardRepository`: callers depend on *what*, not *how*. |
| **Polymorphism** | `Game.playMachineTurn(MoveStrategy)` accepts any implementation (random, lambda in tests, future minimax). |
| **Composition over inheritance** | `Game` *has* a board; `ConsoleApp` *has* a repository and a strategy. No inheritance trees. |
| **Single Responsibility** | Parser parses, Repository stores, Game does turns, Board does rules, Console does I/O. |
| **Dependency injection** | Constructors receive their collaborators (`Scanner`, `PrintStream`, `BoardRepository`, `Random`). |
| **Value objects** | `Position`, `Move`, `Vehicle` are records with value-based `equals`. |
| **Enums with behaviour** | `Player.exitDirection()`, `Direction.sign()`. |
| **Exceptions as design** | Rule violations: unchecked `IllegalMoveException`; bad input: `IllegalArgumentException`/`BoardFormatException`; DB: `RepositoryException`. |
| **Fail fast** | Constructors reject bad data immediately, so bugs surface where they happen. |
| **Javadoc contracts** | Every method documents parameters, return value, and thrown exceptions. |

---

## 6. Design patterns (5 points): learn this section well

You need to show **2-3**. This project has three clear ones. For each: *what is it, where is it, why is it useful,
what would be the alternative*. A design pattern is just a **named, proven way to organise classes** for a common
problem. It is not a library; it is an idea.

### 6.1 Strategy pattern -> `MoveStrategy` / `RandomMoveStrategy`

**Problem**: the machine must choose a move, but *how* it chooses should be replaceable (random now, smarter next
semester).
**Idea**: put the algorithm behind an interface and let the client (`Game`) use only the interface.

```java
@FunctionalInterface
public interface MoveStrategy {
    Optional<Move> chooseMove(Board board, Player player);
}

public class RandomMoveStrategy implements MoveStrategy { ... }

// in Game:
public Optional<Move> playMachineTurn(MoveStrategy strategy) { ... strategy.chooseMove(board, MACHINE) ... }
```

**Parts**: *Strategy* = `MoveStrategy`; *concrete strategy* = `RandomMoveStrategy`; *context* = `Game`.
**Benefits**: `Game` never changes when the algorithm changes (open/closed principle). In `GameTest` I pass a
lambda `(b, p) -> Optional.of(new Move('B', -6))` as a **fake strategy**, so tests are deterministic.
**Say it like this**: "I applied Strategy so the machine's decision logic is exchangeable. Today it's random; adding
a minimax player means writing one new class and changing one line in `Main`."

### 6.2 Repository (DAO) pattern -> `BoardRepository` / `JdbcBoardRepository`

**Problem**: the rest of the program should not contain SQL or know which database is used.
**Idea**: hide persistence behind a collection-like interface: `save`, `load`, `listNames`, `delete`.

```java
public interface BoardRepository {
    void save(String name, Board board);
    Optional<Board> load(String name);
    List<String> listNames();
    boolean delete(String name);
}
```

**Benefits**: the editor (`BoardEditor`) talks only to the interface. Tests use an in-memory H2 database by
changing only the URL. A file-based or fake repository could replace the JDBC one without touching any other class.
`SQLException` (a JDBC detail) is wrapped into `RepositoryException`, so it does not leak upward.
**Say it like this**: "DAO/Repository separates business code from persistence code, so SQL lives in exactly one class."

### 6.3 Command pattern -> `Move`

**Problem**: a player action should be an object you can pass around, compare, log and execute later.
**Idea**: encapsulate "what to do" in an object.

```java
public record Move(char vehicleId, int steps) { ... }

List<Move> moves = board.legalMoves(player);        // actions as data
Board next = board.apply(player, moves.get(i));     // execute one
LOG.info("... played " + move);                     // log it
```

**Why it fits**: the machine's "generate all states and pick one" works *because* moves are values: I generate a
`List<Move>`, pick one, apply it. Moves are also compared with `equals` to check legality
(`legalMoves(...).contains(move)`), and printed in the log (`C+2`).
**Honest note**: this is a *lightweight* Command (an immutable action description; the `Board` is the receiver that
executes it). Classic Command also has `execute()`/`undo()`; if the professor asks, say: "My command object carries
the data, the Board is the receiver; undo is easy because boards are immutable: just keep the previous board."

### 6.4 Bonus ideas you may mention briefly (do not overclaim)

* **Immutable Value Object**: `Position`, `Move`, `Vehicle`, `Board`.
* **Static factory methods**: `Board.empty(...)`, `Board.of(...)`, `BoardParser.parse(...)`, `DefaultBoards.standard()`
  (named creation methods that validate, instead of exposing a messy constructor).
* **Dependency Injection / composition root**: `Main` wires the objects; classes receive collaborators in constructors.
* **Template of "Null Object"-like fallback**: `BoardLoader.loadOrDefault` always returns a usable board.

### Pattern questions you might get

* *"Is `Game` using Strategy?"* Yes: it is the **context**; it holds no algorithm, it calls `chooseMove`.
* *"Difference between Strategy and Command?"* Strategy = interchangeable **algorithm** (how to choose). Command =
  **request/action as an object** (what to do).
* *"Why an interface and not an abstract class?"* No shared state/code; one method; lambdas can implement it.
* *"Is Singleton used?"* No, and I avoided it on purpose (global state makes tests harder).

---

## 7. Tested correctness (15 points): learn this section well

### 7.1 What "business logic" means here
The rules of the game: what is a legal move, how a vehicle slides, when someone wins, whose turn it is, how a level
file is interpreted, how boards are stored. Business logic has **no console and no randomness inside**, so it can
be tested automatically with exact expectations. That was a design goal: UI code is thin, rules are in `model`.

### 7.2 Tools
* **JUnit 5 (Jupiter)**: `@Test` methods, `assertEquals`, `assertTrue`, `assertThrows`.
  `@ParameterizedTest` + `@ValueSource` runs one test with many inputs. `@TempDir` gives a temporary folder.
* **Maven Surefire** runs the tests with `mvn test`. **JaCoCo** writes a coverage report to
  `target/site/jacoco/index.html` (open it to show line/branch coverage).
* **H2 in-memory database** for repository tests: URL `jdbc:h2:mem:<random uuid>;DB_CLOSE_DELAY=-1`, so each test
  gets a fresh, empty database and nothing touches the disk.

### 7.3 Test structure (96 test methods)

| Test class | Tests | What it proves |
|---|---|---|
| `VehicleTest` | 11 | cells for horizontal/vertical; `moved`; rejects bad length (-1,0,1,4,10) and bad ids; hero detection; `Direction`/`Player` basics |
| `BoardTest` | 30 | construction rules, `maxSlide`, **exact move counts**, sliding, blocking, jumping, exit rules, winner, immutability, text round trip |
| `BoardParserTest` | 10 | valid boards, comments/blank lines/CRLF, ragged rows, illegal chars, wrong lengths, gaps, L-shapes, vertical hero |
| `BoardLoaderTest` | 8 | valid file, missing file, invalid file, no heroes -> default board; default board is playable |
| `GameTest` | 10 | human first, turn alternation, illegal move changes nothing, out-of-turn, win/lose, nothing after game over, pass |
| `RandomMoveStrategyTest` | 5 | always legal, **uniform distribution** (7000 draws), same seed = same choice, empty when no moves |
| `JdbcBoardRepositoryTest` | 7 | save/load equality, overwrite, sorted list, delete, bad names, SQL-injection-looking name |
| `NotationAndParserTest` | 8 | "c3" parsing and bad cells, move command parsing and rejects, `exit`, printer output |
| `ConsoleAppTest` | 7 | **end-to-end**: scripted keyboard input in, console output checked, editor save then play |

### 7.4 Techniques to name (this is what earns "exhaustive")

1. **Boundary values**: lengths 1, 2, 3, 4; cell `l6` valid but `m1`, `a0`, `a7` invalid; steps 4 vs 5 vs 6 vs 7 for
   exit (`partialExitIsNotAllowed`).
2. **Equivalence classes**: valid moves / blocked moves / wrong-axis moves / wrong-player exits.
3. **Hand-computed expected values (oracle)**: e.g. on `AA....\n......\n....BB` the human has exactly
   9 legal moves: A+1..+4 (4) + A exit +6 (1) + B-1..-4 (4). I counted these by hand first, then asserted them.
4. **Negative tests**: `assertThrows` for every rule that must be refused.
5. **Immutability tests**: after `apply`, the *old* board still has the vehicle at the old place.
6. **State-machine tests** in `GameTest`: allowed and forbidden transitions of the turn.
7. **Determinism**: randomness is *injected* (`new Random(42)`), or replaced by a lambda strategy, so no flaky tests.
8. **Statistical test**: with 7 legal moves and 7000 draws each move should appear about 1000 times; I accept
   800-1200 (the expected deviation is ~29, so this will not fail by chance, and the seed is fixed anyway).
9. **Round-trip / property test**: `parse(board.toText()).equals(board)`; save to DB then load gives an equal board.
10. **Integration / end-to-end test**: `ConsoleAppTest` drives the whole app through a `Scanner` on a `String`.
11. **Security-minded test**: a board name like `x'; DROP TABLE boards; --` is stored safely because of
    `PreparedStatement`.

### 7.5 Walk through one test line by line (practice saying this)

```java
@Test
void humanExitMakesHumanWinAndRemovesTheHeroCar() {
    Board after = open().apply(Player.HUMAN, new Move('A', 6));   // 1. act
    assertEquals(Player.HUMAN, after.winner().get());              // 2. winner is set
    assertTrue(after.vehicle('A').isEmpty());                      // 3. hero A left the board
    assertTrue(after.vehicle('B').isPresent());                    // 4. others unaffected
}
```
"Arrange, act, assert: `open()` is a 3x6 board where A has a free path; sliding A by 6 cells is the exit; I check
the winner, that the hero car is gone, and that nothing else changed."

### 7.6 Questions you may get on testing
* *"What is not tested?"* `Main` (just wiring), `LogConfig` (file setup) and the console `help` text. Everything with rules is.
* *"Why is Board easy to test?"* Pure functions on immutable data: same input, same output, no I/O.
* *"What is coverage?"* The share of lines/branches executed by tests; JaCoCo reports it. Coverage shows what is
  *not* tested; it does not prove the assertions are good.
* *"How do you test randomness?"* Inject the `Random` with a seed, or replace the strategy with a lambda; plus one statistical test.
* *"Unit vs integration?"* Unit = one class in isolation (`BoardTest`); integration = parts working together
  (`JdbcBoardRepositoryTest` with a real DB, `ConsoleAppTest` with parser + game + repository).

---

## 8. Saving into a relational database (5 points)

* **Database**: H2, embedded, pure Java; file `data/rushhour.mv.db`. URL: `jdbc:h2:file:./data/rushhour`.
* **Table**: `boards(name VARCHAR(64) PRIMARY KEY, row_count INT, col_count INT, layout VARCHAR(4000))`.
  `layout` is `Board.toText()` (the same text as in a level file). `rows` is a reserved word in some databases,
  therefore `row_count`.
* **JDBC steps** (be able to say them): `DriverManager.getConnection(url)` -> `PreparedStatement` with `?`
  parameters -> `setString/setInt` -> `executeUpdate` (INSERT/UPDATE/DELETE) or `executeQuery` + `ResultSet` (SELECT)
  -> close everything. I use **try-with-resources**, so connections close even on exceptions.
* **Why PreparedStatement**: prevents SQL injection and handles quoting; tested with a malicious-looking name.
* **Save = upsert**: first `UPDATE ... WHERE name = ?`; if 0 rows changed then `INSERT`. Portable SQL, no vendor `MERGE`.
* **Errors**: `SQLException` is caught and rethrown as unchecked `RepositoryException` (the checked exception does
  not leak into the UI).
* **Schema creation**: `CREATE TABLE IF NOT EXISTS` in the constructor.
* **Where used**: editor commands `save`, `load`, `list`, `delete`.

Possible questions: *"Why not store each vehicle in its own table?"* A normalised design (boards 1-N vehicles) is
possible; I store the board as its canonical text because a board is always loaded/saved as a whole and the text
format is already validated by the parser. *"What if two boards have the same name?"* Overwritten (primary key + upsert).

---

## 9. Git and Maven (5 points)

### Git: show a real history
Make small, meaningful commits as you read through the project (do this yourself; messages in your own words):

```bash
cd rush-hour
git init
git add pom.xml .gitignore README.md
git commit -m "Maven project skeleton"
git add src/main/java/rushhour/model
git commit -m "Model: Position, Vehicle, Move, Board with rules"
git add src/test/java/rushhour/model
git commit -m "Unit tests for model"
git add src/main/java/rushhour/io src/test/java/rushhour/io levels
git commit -m "Board text format, parser, loader, default level"
git add src/main/java/rushhour/game src/main/java/rushhour/ai src/test/java/rushhour/game src/test/java/rushhour/ai
git commit -m "Game turns, Strategy pattern, random machine"
git add src/main/java/rushhour/db src/test/java/rushhour/db
git commit -m "JDBC repository (H2) and tests"
git add .
git commit -m "Console UI, board editor, logging, docs"
git log --oneline
```
Optional: push to GitHub/GitLab. `.gitignore` keeps `target/`, `data/` and `*.log` out of version control
(generated files do not belong in Git). Know: commit, staging area, `git status`, `git diff`, branch, merge.

### Maven: what the `pom.xml` says
* Coordinates `groupId/artifactId/version`; Java 17 (`maven.compiler.release`).
* Dependencies: `h2` (runtime database), `junit-jupiter` (scope `test`, not shipped).
* Plugins: Surefire (runs tests), Exec (`mvn exec:java` starts the game), JaCoCo (coverage), Javadoc.
* Standard layout: `src/main/java`, `src/test/java`; output in `target/`.
* Lifecycle: `compile` -> `test` -> `package`. Commands: `mvn clean test`, `mvn compile exec:java`,
  `mvn javadoc:javadoc`, `mvn package`.

---

## 10. Correct game play (10 points): live demo script

Run `mvn compile exec:java`, then:

1. `show` -> board with column letters a-l and rows 1-6. A is on row 3, B on row 5.
2. `play`. Try a **wrong** input to show validation: `banana`, then `C right 1` ("C is vertical and cannot move right").
3. Try a **blocked** move: `A right 2` -> "Illegal move A+2 for HUMAN" (car F stands on d3, A may only slide 1 cell). `K up 5` is also illegal (only 4 free cells above K).
4. Make a legal move, e.g. `K up 2` (K leaves B's row, so B gets room to move). Watch "Machine plays ...".
5. Show **long slides**: `C down 3` (a vehicle moves several cells in one turn).
6. To demo a win quickly, use the small level: create `levels/tiny.txt` with
   ```
   AA....
   ......
   ....BB
   ```
   run `mvn compile exec:java -Dexec.args="levels/tiny.txt"`, type `play` then `A exit` -> "You win!".
7. Show the editor: `edit`, `new 3 6`, `add A a1 2 h`, `add B e3 2 h`, `save demo`, `done`. Restart the program, `edit`,
   `list`, `load demo` -> persisted in the database.
8. Open `rush-hour.log` -> every move logged with time stamp, who played what.

Edge cases the game handles: wrong turn, illegal slide, vehicle off-board, overlapping vehicles in editor,
duplicate id, hero cars vertical, broken level file (falls back to default), no hero cars (cannot `play`).

**Interpretation notes (say them before they are asked):**
* Hero car A always exits right, B always left; both are horizontal, on any rows.
* Only the owner can make the exit move; either player can push the other's hero car around.
* To exit, the car slides completely off the grid; partial exit is not a legal move.
* Level file format: `.txt` grid (`.` empty, letters = vehicles). The task allowed txt/xml/json; I chose txt.

---

## 11. Likely questions (with short answers)

**Why is `Board` immutable?** Safe sharing, easy successor generation for the machine, no undo logic, trivial tests.

**What is the time complexity of `legalMoves`?** For V vehicles and at most max(N, M) cells each: O(V * (N+M)) for
generation, plus O(L) per `maxSlide` step. Tiny for 6x12.

**Why does `apply` call `legalMoves(...).contains(move)`?** One single source of truth for legality: what the
machine may choose is exactly what the human may do. Slightly less efficient than checking one move, but simpler and
impossible to get inconsistent.

**Why records?** Immutable data carriers with generated `equals/hashCode/toString`; `Move` and `Position` are used
as map keys and compared in tests.

**Why `Optional`?** To say "maybe no value" in the type (`vehicle(id)`, `winner()`, `chooseMove`) instead of returning null.

**Why unchecked exceptions?** Rule violations and bad input are programmer/user errors handled at the UI boundary;
checked exceptions would clutter every signature. `SQLException` and `IOException` are checked and handled where they occur.

**What is `final` on `Board` for?** The class cannot be subclassed, so nobody can break immutability.

**How does the machine "generate the state space"?** `legalMoves(MACHINE)` lists all moves; each move maps to exactly
one successor board via `apply`. Choosing a move uniformly equals choosing a successor state uniformly.

**What does `Collections.unmodifiableSortedMap(new TreeMap<>(...))` do?** Defensive copy plus read-only view, so the
caller cannot mutate the internal vehicle map; sorted so output and move order are deterministic.

**How does logging work?** `java.util.logging`: each class has `Logger.getLogger(X.class.getName())`; `LogConfig` attaches
a `FileHandler` to the `rushhour` logger and disables console output. Levels used: INFO (moves, saves) and WARNING
(invalid level file).

**What would you improve?** A smarter machine (a new `MoveStrategy`: minimax / BFS), undo using stored boards, JSON level
files, a GUI. All fit the existing structure.

**Which part was hardest?** Defining the exit rule precisely (steps needed to leave the grid) and keeping `Board` immutable
and valid with a single validating constructor.

---

## 12. Quick facts to memorise

* 26 source files, about 1900 lines including Javadoc; 9 test classes, 96 test methods.
* Packages: `model`, `game`, `ai`, `io`, `db`, `cli`, `util`.
* Default board: 6 rows x 12 columns. A on row 3 (exits right), B on row 5 (exits left).
* Patterns: **Strategy** (`MoveStrategy`), **Repository/DAO** (`BoardRepository`), **Command** (`Move`).
* DB: H2 embedded, table `boards`, JDBC with `PreparedStatement`, try-with-resources.
* Tests: JUnit 5 + H2 in-memory; JaCoCo for coverage; injected `Random` for determinism.
* Run: `mvn compile exec:java` | Test: `mvn test` | Docs: `mvn javadoc:javadoc`.
