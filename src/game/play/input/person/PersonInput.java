package game.play.input.person;

import game.Game;
import game.location.Direction;
import game.location.Location;
import utility.ConsoleInput;

/** Hamleyi klavyeden okur: sag taraftaki rakam tuslari yon, 5 geri adim. */
public class PersonInput implements IPlayerInput {

    private final Game game;

    public PersonInput(Game game) {
        this.game = game;
    }

    /** Gecerli bir hamle girilene kadar sorar. */
    @Override
    public Direction getInput() {
        while (true) {
            System.out.println("Please enter direction number (7 8 9 / 4 6 / 1 2 3, back : 5) : ");
            String text = ConsoleInput.readLine().trim();
            Direction direction = text.matches("\\d") ? Direction.fromKey(Integer.parseInt(text)) : null;
            if (isPlayable(direction)) {
                return direction;
            }
            System.out.println("You can not go that direction, please choose another direction : " + text);
        }
    }

    boolean isPlayable(Direction direction) {
        if (direction == null) {
            return false;
        }
        if (direction == Direction.BACK) {
            return game.getPlayer().getStep() > 1;
        }
        Location location = game.getPlayer().getLocation();
        return game.getModel().isFree(location.getX() + direction.dx, location.getY() + direction.dy);
    }
}
