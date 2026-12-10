package rushhour.model;

/** The fixed axis along which a vehicle lies and slides. A vehicle can never rotate. */
public enum Orientation {
    /** The vehicle occupies consecutive cells in one row and slides left/right. */
    HORIZONTAL,
    /** The vehicle occupies consecutive cells in one column and slides up/down. */
    VERTICAL;

    /**
     * Row change when stepping one cell along this axis.
     *
     * @return 1 for VERTICAL, otherwise 0
     */
    public int rowStep() {
        return this == VERTICAL ? 1 : 0;
    }

    /**
     * Column change when stepping one cell along this axis.
     *
     * @return 1 for HORIZONTAL, otherwise 0
     */
    public int colStep() {
        return this == HORIZONTAL ? 1 : 0;
    }
}
