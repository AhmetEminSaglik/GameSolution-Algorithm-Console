package game.move;

import game.Game;
import game.gamerepo.Model;
import game.gamerepo.player.Player;
import game.gamerepo.player.Score;
import game.location.Direction;
import game.location.Location;
import trace.Trace;

public class MoveBack extends Move {

    private final StartSquares startSquares;

    public MoveBack(Game game, MoveListener listener) {
        super(game, listener);
        startSquares = new StartSquares(game);
    }

    /** Kareyi bosaltir ve onceki adimin karesine doner. 1. adimdaysa siradaki baslangic karesine gecer. */
    @Override
    public void play(Direction direction) {
        Player player = game.getPlayer();
        if (player.getStep() == 1) {
            startSquares.finishCurrent();
            startSquares.moveToNext();
            return;
        }
        if (Trace.ENABLED) Trace.log("back", "step=" + player.getStep());

        Model model = game.getModel();
        Location location = player.getLocation();
        countDummyBackStep(player, model);
        player.forgetTriedDirections();
        model.clearSquare(location.getX(), location.getY());

        player.decreaseStep();
        player.getScore().increaseCounterTotalBackStep();
        int cell = model.cellAtStep(player.getStep());
        location.set(cell / model.getColCount(), cell % model.getColCount());

        listener.afterBack();
    }

    /** Cozum bulmadan donulen her dalin ILK geri adimi "bosa" sayilir; cozumden donus sayilmaz. */
    private static void countDummyBackStep(Player player, Model model) {
        Score score = player.getScore();
        if (player.getStep() == model.getTotalSquareCount()) {
            score.unlockCounterOfMovingBackLose();
        }
        if (score.isLockedCounterOfMovingBackLose()) {
            score.increaseCounterOfDummyBackMove();
            score.unlockCounterOfMovingBackLose();
        }
    }
}
