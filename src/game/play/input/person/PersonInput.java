package game.play.input.person;

import errormessage.ErrorMessage;
import game.Game;
import game.location.Direction;
import game.play.input.BaseControlInput;

public class PersonInput extends BaseControlInput {

    private final SafeScannerInput scannerInput = new SafeScannerInput();

    public PersonInput(Game game) {
        super(game);
    }

    /** Gecerli bir hamle girilene kadar sorar. */
    @Override
    public Direction getInput() {
        while (true) {
            int key = scannerInput.getInput();
            Direction direction = Direction.fromKey(key);
            if (isPlayable(direction)) {
                return direction;
            }
            ErrorMessage.appearClassicError(getClass(), "You can not go that direction, please choose another direction. choose : " + key);
        }
    }

    boolean isPlayable(Direction direction) {
        if (direction == null) {
            return false;
        }
        if (direction == Direction.BACK) {
            return game.getPlayer().getStep() > 1;
        }
        return game.getModel().isFree(game.getPlayer().getLocation().getX() + direction.dx,
                game.getPlayer().getLocation().getY() + direction.dy);
    }
}
