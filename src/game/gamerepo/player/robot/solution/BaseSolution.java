package game.gamerepo.player.robot.solution;

import game.Game;
import game.location.Direction;
import game.move.MoveListener;

/** Robotun sirada nereye gidecegine karar veren algoritma. */
public abstract class BaseSolution implements MoveListener {

    private final Game game;

    protected BaseSolution(Game game) {
        this.game = game;
    }

    /** Siradaki yon; ilerlenemiyorsa {@link Direction#BACK}. */
    public abstract Direction getLocationInput(Game game);

    public abstract Integer getSolutionCreatedOrder();

    public Game getGame() {
        return game;
    }

    public final String getSolutionFileName() {
        return "Solution-" + getSolutionCreatedOrder() + "-" + game.getModel().getGameMapAreaName();
    }
}
