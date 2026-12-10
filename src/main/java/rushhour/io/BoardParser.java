package rushhour.io;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import rushhour.model.Board;
import rushhour.model.Orientation;
import rushhour.model.Position;
import rushhour.model.Vehicle;

/**
 * Converts board text into a {@link Board}.
 *
 * <p>Format: one text line per board row, all lines equally long. '.' is an empty cell, an
 * uppercase letter is part of the vehicle with that id. Empty lines and lines starting with '#'
 * are ignored. 'A' is the human's hero car, 'B' the machine's.
 * <pre>
 * # example
 * AA..C.
 * ....C.
 * ....BB
 * </pre>
 */
public final class BoardParser {

    private BoardParser() {
    }

    /**
     * Parses board text.
     *
     * @param text the text in the format described above
     * @return the board
     * @throws BoardFormatException if the text is empty, not rectangular, has illegal characters,
     *                              or the letters do not form valid vehicles
     */
    public static Board parse(String text) {
        List<String> lines = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (!line.isEmpty() && !line.startsWith("#")) {
                lines.add(line);
            }
        }
        if (lines.isEmpty()) {
            throw new BoardFormatException("The board text contains no rows");
        }
        int cols = lines.get(0).length();
        Map<Character, List<Position>> cellsById = new TreeMap<>();
        for (int r = 0; r < lines.size(); r++) {
            String line = lines.get(r);
            if (line.length() != cols) {
                throw new BoardFormatException("Row " + (r + 1) + " has " + line.length()
                        + " cells but row 1 has " + cols);
            }
            for (int c = 0; c < cols; c++) {
                char ch = line.charAt(c);
                if (ch == Board.EMPTY) {
                    continue;
                }
                if (ch < 'A' || ch > 'Z') {
                    throw new BoardFormatException("Illegal character '" + ch + "' in row " + (r + 1));
                }
                cellsById.computeIfAbsent(ch, k -> new ArrayList<>()).add(new Position(r, c));
            }
        }
        List<Vehicle> vehicles = new ArrayList<>();
        for (Map.Entry<Character, List<Position>> e : cellsById.entrySet()) {
            vehicles.add(toVehicle(e.getKey(), e.getValue()));
        }
        try {
            return Board.of(lines.size(), cols, vehicles);
        } catch (IllegalArgumentException e) {
            throw new BoardFormatException(e.getMessage());
        }
    }

    /**
     * Turns the cells of one letter into a vehicle, checking it is a straight unbroken line.
     *
     * @param id    the vehicle letter
     * @param cells its cells in reading order (top to bottom, left to right)
     * @return the vehicle
     * @throws BoardFormatException if the length is wrong or the cells are not a straight line
     */
    private static Vehicle toVehicle(char id, List<Position> cells) {
        if (cells.size() < Vehicle.MIN_LENGTH || cells.size() > Vehicle.MAX_LENGTH) {
            throw new BoardFormatException("Vehicle " + id + " has " + cells.size() + " cells, allowed: "
                    + Vehicle.MIN_LENGTH + "-" + Vehicle.MAX_LENGTH);
        }
        Position first = cells.get(0);
        Orientation o = cells.get(1).row() == first.row() ? Orientation.HORIZONTAL : Orientation.VERTICAL;
        for (int i = 0; i < cells.size(); i++) {
            Position expected = first.plus(o.rowStep() * i, o.colStep() * i);
            if (!cells.get(i).equals(expected)) {
                throw new BoardFormatException("Vehicle " + id + " must be a straight, unbroken line");
            }
        }
        return new Vehicle(id, first, cells.size(), o);
    }
}
