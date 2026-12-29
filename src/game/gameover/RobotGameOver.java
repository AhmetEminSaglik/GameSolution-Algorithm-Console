package game.gameover;

import game.Game;
import game.location.Direction;
import game.move.StartSquares;

/** Son baslangic karesinde 1. adima donulmus ve denenmemis yon kalmamissa tum cozumler bulunmustur. */
public class RobotGameOver implements IGameOver {

    private final StartSquares startSquares;

    public RobotGameOver(Game game) {
        startSquares = new StartSquares(game);
    }

    @Override
    public boolean isGameOver(Game game) {
        if (game.getPlayer().getStep() != 1 || !startSquares.isLast()) {
            return false;
        }
        for (Direction direction : Direction.FORWARD) {
            if (game.getPlayer().canGo(direction)) {
                return false;
            }
        }
        return true;
    }
}
