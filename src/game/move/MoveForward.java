package game.move;

import game.Game;
import game.gamerepo.player.Player;
import game.location.Direction;
import game.location.Location;
import trace.Trace;

public class MoveForward extends Move {

    public MoveForward(Game game, MoveListener listener) {
        super(game, listener);
    }

    /** Yonu bu adimda denendi diye isaretler, yeni kareye gecer ve adim numarasini yazar. */
    @Override
    public void play(Direction direction) {
        if (Trace.ENABLED) Trace.log("forward", "step=" + game.getPlayer().getStep() + " dir=" + direction);
        listener.beforeForward(direction);

        Player player = game.getPlayer();
        Location location = player.getLocation();
        player.markTried(direction);
        location.set(location.getX() + direction.dx, location.getY() + direction.dy);
        player.increaseStep();
        game.getModel().placeStep(player.getStep(), location.getX(), location.getY());
        player.getScore().lockCounterOfMovingBackLose();
    }
}
