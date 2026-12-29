package game.play.input.robot;

import game.Game;
import game.gamerepo.player.robot.solution.BaseSolution;
import game.location.Direction;
import game.play.input.person.IPlayerInput;

/** Hamleyi secilen cozum algoritmasina sorar. */
public class RobotInput implements IPlayerInput {

    private final BaseSolution solution;
    private final Game game;

    public RobotInput(BaseSolution solution, Game game) {
        this.solution = solution;
        this.game = game;
    }

    @Override
    public Direction getInput() {
        return solution.getLocationInput(game);
    }
}
