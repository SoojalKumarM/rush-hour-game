# Two-player Rush Hour (Java, JDBC, Maven)

Command-line game: a human (hero car **A**, exits right) plays against a machine (hero car **B**, exits left)
that picks a uniformly random legal move. Includes a board editor that saves boards to an embedded SQL database (H2).

## Run
```
mvn compile exec:java                 # default board
mvn compile exec:java -Dexec.args="levels/level1.txt"   # board from a text file
mvn test                              # unit tests (+ coverage in target/site/jacoco/index.html)
mvn javadoc:javadoc                   # developer docs in target/site/apidocs/index.html
```
Requires JDK 17+ and Maven 3.8+. Logs go to `rush-hour.log`, the database to `data/rushhour.mv.db`.

## Commands in the game
`C down 2`, `A right 3`, `A exit` (leave the board when the way is free), `help`, `quit`.

## Menu / editor
`play`, `edit`, `show`, `quit`. In the editor: `new 6 12`, `add C c1 2 v`, `remove C`, `save name`, `load name`,
`list`, `delete name`, `import file`, `export file`, `done`, `cancel`.

## Package overview
| package | responsibility |
|---|---|
| `rushhour.model` | rules: `Board`, `Vehicle`, `Move`, `Position`, enums |
| `rushhour.game` | turn handling: `Game` |
| `rushhour.ai` | `MoveStrategy` interface + `RandomMoveStrategy` |
| `rushhour.io` | board text format: `BoardParser`, `BoardLoader`, `DefaultBoards` |
| `rushhour.db` | `BoardRepository` interface + `JdbcBoardRepository` |
| `rushhour.cli` | console user interface |
| `rushhour.util` | logging setup |
