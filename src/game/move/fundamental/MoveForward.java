package game.move.fundamental;

import game.Game;
import game.gamerepo.updategamemodel.UpdateForMovedForward;
import game.move.Move;
import game.move.MoveListener;
import trace.Trace;

public class MoveForward extends Move {

    private final MoveListener listener;

    public MoveForward(Game game) {
        this(game, MoveListener.NONE);
    }

    public MoveForward(Game game, MoveListener listener) {
        super(game);
        this.listener = listener;
        updateValuesInGameModel = new UpdateForMovedForward(game);
    }

    @Override
    public void updateVisitedDirection() {
        if (Trace.ENABLED) Trace.log("forward", "step=" + game.getPlayer().getStep()
                + " dir=" + getDirection());
        game.getPlayer().getScore().lockCounterOfMovingBackLose();
        updateValuesInGameModel.updateValueVisitedDirection(getDirection());
    }

    @Override
    public void updateBeforeStep() {
        listener.beforeForward(getDirection());
    }

    @Override
    public boolean isRequiredToChangeStartLocation() {
        return false;
    }

    @Override
    public void updateAfterStep() {
        updatePlayerLocation();
        updateVisitedArea();
        updateVisitedDirection();
    }

    @Override
    public String toString() {
        return "MoveForward{}";
    }
}
