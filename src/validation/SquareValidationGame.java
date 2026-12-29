package validation;

import errormessage.InvalidGameConfigException;

public class SquareValidationGame {

    /** Harita bir kenarinda en az bu kadar kareden olusmali. */
    public static final int MIN_MAP_SIZE = 5;

    int horizontalSquares;
    int verticalSquares;

    public SquareValidationGame(int verticalSquares, int horizontalSquares) throws InvalidGameConfigException {

        if (verticalSquares >= MIN_MAP_SIZE && horizontalSquares >= MIN_MAP_SIZE) {
            this.verticalSquares = verticalSquares;
            this.horizontalSquares = horizontalSquares;
        } else {
            throw new InvalidGameConfigException(
                    "Harita en az " + MIN_MAP_SIZE + "x" + MIN_MAP_SIZE
                            + " olmali (girilen: " + verticalSquares + " x " + horizontalSquares + ")");
        }

    }

}
