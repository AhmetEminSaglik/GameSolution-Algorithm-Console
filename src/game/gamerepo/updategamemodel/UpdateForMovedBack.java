package game.gamerepo.updategamemodel;

import game.Game;
import game.location.Direction;
import game.move.seal.Signature;

public class UpdateForMovedBack extends UpdateValuesInGameModel {

    public UpdateForMovedBack(Game game) {
        super(game);
    }

    @Override
    public void updatePlayerStepValue() {
        game.getPlayer().decreaseStep();
        game.getPlayer().getScore().increaseCounterTotalBackStep();
    }

    @Override
    Signature ifMovedForwardThenSealTheLocation() {
        return Signature.UNSEAL;
    }

    @Override
    public void updateValueVisitedDirection(Direction direction) {
        int step = player.getStep();
        if (step < game.getModel().getTotalSquareCount()) {
            player.updateVisitedDirection(ifMovedForwardThenSealTheLocation().isSealed(), step, direction);
        }
    }


}
