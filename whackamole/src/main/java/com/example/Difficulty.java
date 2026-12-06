package com.example;

/**
 * Available game difficulties and their corresponding square board sizes.
 */
public enum Difficulty {
    EASY(3),
    MEDIUM(4),
    HARD(5);

    private final int boardSize;

    /**
     * Creates a difficulty with the specified square board dimension.
     *
     * @param boardSize number of rows and columns
     */
    Difficulty(int boardSize) {
        this.boardSize = boardSize;
    }

    /**
     * Returns the board dimension associated with this difficulty.
     *
     * @return the number of rows and columns
     */
    public int getBoardSize() {
        return boardSize;
    }
}
