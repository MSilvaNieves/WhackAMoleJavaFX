package com.example;

/**
 * Available game difficulties and their corresponding square board sizes.
 */
public enum Difficulty {
    EASY(3),
    MEDIUM(4),
    HARD(5);

    private final int boardSize;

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

    @Override
    public String toString() {
        return switch (this) {
            case EASY -> "Easy";
            case MEDIUM -> "Medium";
            case HARD -> "Hard";
        };
    }
}
