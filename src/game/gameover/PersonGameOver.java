package game.gameover;

import game.Game;
import game.location.Direction;
import game.location.Location;

/** Gidilecek bos kare kalmadiysa oyun biter. */
public class PersonGameOver implements IGameOver {

    @Override
    public boolean isGameOver(Game game) {
        Location location = game.getPlayer().getLocation();
        for (Direction direction : Direction.FORWARD) {
            if (game.getModel().isFree(location.getX() + direction.dx, location.getY() + direction.dy)) {
                return false;
            }
        }
        return true;
    }
}
