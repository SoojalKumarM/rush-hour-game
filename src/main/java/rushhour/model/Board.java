package rushhour.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The game board: an N x M grid plus the vehicles standing on it. This class holds ALL the rules
 * ("business logic") of Rush Hour.
 *
 * <p>A Board is <b>immutable</b>. Every change ({@link #withVehicle}, {@link #apply}, ...) returns a
 * <em>new</em> Board and leaves the old one untouched. That makes it safe to generate every possible
 * next state (needed by the machine opponent) without copying or undoing anything.
 *
 * <p>Rules enforced here:
 * <ul>
 *   <li>vehicles stay inside the grid and never overlap;</li>
 *   <li>hero cars 'A' (human) and 'B' (machine) are horizontal;</li>
 *   <li>a vehicle slides any number of free cells along its axis, it cannot jump over others;</li>
 *   <li>a hero car may leave the grid through its owner's exit edge, but only when the whole path to
 *       that edge is free, and only the owner can make that move; then the owner wins.</li>
 * </ul>
 */
public final class Board {

    /** Character used for an empty cell in text form. */
    public static final char EMPTY = '.';

    private final int rows;
    private final int cols;
    private final SortedMap<Character, Vehicle> vehicles;
    private final Player winner;
    private final char[][] grid;

    private Board(int rows, int cols, Map<Character, Vehicle> vehicles, Player winner) {
        if (rows < 1 || cols < 1) {
            throw new IllegalArgumentException("Board must be at least 1x1 but was " + rows + "x" + cols);
        }
        this.rows = rows;
        this.cols = cols;
        this.winner = winner;
        this.vehicles = Collections.unmodifiableSortedMap(new TreeMap<>(vehicles));
        this.grid = new char[rows][cols];
        for (char[] line : grid) {
            java.util.Arrays.fill(line, EMPTY);
        }
        for (Vehicle v : this.vehicles.values()) {
            if (v.isHero() && v.orientation() != Orientation.HORIZONTAL) {
                throw new IllegalArgumentException("Hero car " + v.id() + " must be horizontal");
            }
            for (Position p : v.cells()) {
                if (!inBounds(p)) {
                    throw new IllegalArgumentException("Vehicle " + v.id() + " leaves the board at " + p);
                }
                if (grid[p.row()][p.col()] != EMPTY) {
                    throw new IllegalArgumentException("Vehicle " + v.id() + " overlaps vehicle "
                            + grid[p.row()][p.col()]);
                }
                grid[p.row()][p.col()] = v.id();
            }
        }
    }

    /**
     * Creates a board without vehicles.
     *
     * @param rows number of rows (N), at least 1
     * @param cols number of columns (M), at least 1
     * @return the empty board
     * @throws IllegalArgumentException if a dimension is below 1
     */
    public static Board empty(int rows, int cols) {
        return new Board(rows, cols, Map.of(), null);
    }

    /**
     * Creates a board with the given vehicles.
     *
     * @param rows     number of rows
     * @param cols     number of columns
     * @param vehicles the vehicles; ids must be unique
     * @return the board
     * @throws IllegalArgumentException on duplicate ids, overlaps, vehicles outside the grid
     *                                  or vertical hero cars
     */
    public static Board of(int rows, int cols, Collection<Vehicle> vehicles) {
        Map<Character, Vehicle> map = new TreeMap<>();
        for (Vehicle v : vehicles) {
            if (map.putIfAbsent(v.id(), v) != null) {
                throw new IllegalArgumentException("Duplicate vehicle id " + v.id());
            }
        }
        return new Board(rows, cols, map, null);
    }

    /**
     * Returns a new board with one more vehicle (used by the board editor).
     *
     * @param vehicle the vehicle to add
     * @return the new board
     * @throws IllegalArgumentException if the id is used, it overlaps, or leaves the grid
     */
    public Board withVehicle(Vehicle vehicle) {
        Map<Character, Vehicle> next = new TreeMap<>(vehicles);
        if (next.putIfAbsent(vehicle.id(), vehicle) != null) {
            throw new IllegalArgumentException("Vehicle id " + vehicle.id() + " is already used");
        }
        return new Board(rows, cols, next, winner);
    }

    /**
     * Returns a new board without the given vehicle (used by the board editor).
     *
     * @param id the vehicle letter
     * @return the new board
     * @throws IllegalArgumentException if there is no such vehicle
     */
    public Board withoutVehicle(char id) {
        Map<Character, Vehicle> next = new TreeMap<>(vehicles);
        if (next.remove(id) == null) {
            throw new IllegalArgumentException("No vehicle " + id + " on the board");
        }
        return new Board(rows, cols, next, winner);
    }

    /**
     * Number of rows (N).
     *
     * @return the row count
     */
    public int rows() {
        return rows;
    }

    /**
     * Number of columns (M).
     *
     * @return the column count
     */
    public int cols() {
        return cols;
    }

    /**
     * The winner, if a hero car has already left the board.
     *
     * @return the winning player or empty while the game is running
     */
    public Optional<Player> winner() {
        return Optional.ofNullable(winner);
    }

    /**
     * All vehicles sorted by id.
     *
     * @return an unmodifiable collection
     */
    public Collection<Vehicle> vehicles() {
        return vehicles.values();
    }

    /**
     * Looks up a vehicle by its letter.
     *
     * @param id the letter
     * @return the vehicle or empty
     */
    public Optional<Vehicle> vehicle(char id) {
        return Optional.ofNullable(vehicles.get(id));
    }

    /**
     * Tells which vehicle covers a cell.
     *
     * @param p the cell
     * @return the vehicle or empty if the cell is free or outside the board
     */
    public Optional<Vehicle> vehicleAt(Position p) {
        if (!inBounds(p) || grid[p.row()][p.col()] == EMPTY) {
            return Optional.empty();
        }
        return Optional.of(vehicles.get(grid[p.row()][p.col()]));
    }

    /**
     * Whether a cell is inside the grid.
     *
     * @param p the cell
     * @return true if 0 &lt;= row &lt; N and 0 &lt;= col &lt; M
     */
    public boolean inBounds(Position p) {

        return p.row() >= 0 && p.row() < rows && p.col() >= 0 && p.col() < cols;

    }

    /**
     * A board can be played when both hero cars exist and nobody has won yet.
     *
     * @return true if the game can start from this board
     */
    public boolean isPlayable() {
        return winner == null && vehicles.containsKey(Player.HUMAN.heroId())
                && vehicles.containsKey(Player.MACHINE.heroId());
    }

    /**
     * Counts the free cells in front of a vehicle in one direction along its axis.
     *
     * @param id   the vehicle
     * @param sign +1 for right/down, -1 for left/up
     * @return number of consecutive free cells (0 if blocked or at the edge)
     * @throws IllegalArgumentException if there is no such vehicle
     */
    public int maxSlide(char id, int sign) {
        Vehicle v = vehicles.get(id);
        if (v == null) {
            throw new IllegalArgumentException("No vehicle " + id + " on the board");
        }
        Orientation o = v.orientation();
        Position front = sign > 0 ? v.cells().get(v.length() - 1) : v.origin();
        int dRow = o.rowStep() * sign;
        int dCol = o.colStep() * sign;
        int free = 0;
        Position p = front.plus(dRow, dCol);
        while (inBounds(p) && grid[p.row()][p.col()] == EMPTY) {
            free++;
            p = p.plus(dRow, dCol);
        }
        return free;
    }

    /**
     * Steps a hero car needs to slide completely out of the grid, if the way is free.
     *
     * @param v     the vehicle
     * @param mover the player who wants to exit
     * @return the signed step count, or empty if v is not the mover's hero or the path is blocked
     */
    private OptionalInt exitSteps(Vehicle v, Player mover) {
        if (v.owner().filter(o -> o == mover).isEmpty()) {
            return OptionalInt.empty();
        }
        int sign = mover.exitDirection().sign();
        int cellsToEdge = sign > 0 ? cols - (v.origin().col() + v.length()) : v.origin().col();
        if (maxSlide(v.id(), sign) != cellsToEdge) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(sign > 0 ? cols - v.origin().col() : -(v.origin().col() + v.length()));
    }

    /**
     * The winning move of a player, if it is currently available.
     *
     * @param player the player
     * @return the exit move of the player's hero car, or empty if it is missing or blocked
     */
    public Optional<Move> exitMove(Player player) {
        Vehicle hero = vehicles.get(player.heroId());
        if (hero == null || winner != null) {
            return Optional.empty();
        }
        return exitSteps(hero, player).stream().mapToObj(s -> new Move(hero.id(), s)).findFirst();
    }

    /**
     * Generates every legal move of a player: all slides of all vehicles (own hero, opponent's
     * hero and neutral ones) of 1..k free cells in both directions, plus the player's exit move.
     *
     * @param mover the player to move
     * @return the legal moves (empty if the game is already won)
     */
    public List<Move> legalMoves(Player mover) {
        List<Move> moves = new ArrayList<>();
        if (winner != null) {
            return moves;
        }
        for (Vehicle v : vehicles.values()) {
            int forward = maxSlide(v.id(), 1);
            int backward = maxSlide(v.id(), -1);
            for (int s = 1; s <= forward; s++) {
                moves.add(new Move(v.id(), s));
            }
            for (int s = 1; s <= backward; s++) {
                moves.add(new Move(v.id(), -s));
            }
        }
        exitMove(mover).ifPresent(moves::add);
        return moves;
    }

    /**
     * Executes a move and returns the resulting board; this board stays unchanged.
     *
     * @param mover the player making the move
     * @param move  the move to execute
     * @return the new board (with a winner set if the move was an exit)
     * @throws IllegalMoveException if the move is not legal for this player in this position
     */
    public Board apply(Player mover, Move move) {
        if (winner != null) {
            throw new IllegalMoveException("The game is already over");
        }
        if (!legalMoves(mover).contains(move)) {
            throw new IllegalMoveException("Illegal move " + move + " for " + mover);
        }
        Vehicle v = vehicles.get(move.vehicleId());
        Map<Character, Vehicle> next = new TreeMap<>(vehicles);
        if (exitMove(mover).filter(move::equals).isPresent()) {
            next.remove(v.id());
            return new Board(rows, cols, next, mover);
        }
        next.put(v.id(), v.moved(move.steps()));
        return new Board(rows, cols, next, null);
    }

    /**
     * The board as plain text: one line per row, '.' for empty cells, the vehicle id letter
     * for occupied cells. This is the file format and the format stored in the database.
     *
     * @return the text, lines separated by '\n' (no trailing newline)
     */
    public String toText() {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < rows; r++) {
            if (r > 0) {
                sb.append('\n');
            }
            sb.append(grid[r]);
        }
        return sb.toString();
    }

    /**
     * Two boards are equal when size, vehicles and winner are equal.
     *
     * @param o the other object
     * @return true if equal
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Board other)) {
            return false;
        }
        return rows == other.rows && cols == other.cols && winner == other.winner
                && vehicles.equals(other.vehicles);
    }

    /**
     * Hash code consistent with {@link #equals(Object)}.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(rows, cols, vehicles, winner);
    }

    /**
     * Same as {@link #toText()}, handy for debugging and test failure messages.
     *
     * @return the board text
     */
    @Override
    public String toString() {
        return toText();
    }
}
