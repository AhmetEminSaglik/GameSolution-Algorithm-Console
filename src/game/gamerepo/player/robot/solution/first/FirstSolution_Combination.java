package game.gamerepo.player.robot.solution.first;

import game.Game;
import game.gamerepo.player.robot.solution.BaseSolution;
import game.location.Direction;
import game.move.fundamental.MoveBack;
import game.move.fundamental.MoveForward;

/** Sezgisel yok: yonleri sirayla dener, uygun olan ilkine gider, hicbiri olmazsa geri doner. */
public class FirstSolution_Combination extends BaseSolution {

    public FirstSolution_Combination(Game game) {
        super(game);
    }

    @Override
    public Direction getLocationInput(Game game) {
        for (Direction direction : Direction.FORWARD) {
            if (game.getPlayer().canGo(direction)) {
                return direction;
            }
        }
        return Direction.BACK;
    }

    @Override
    public void buildRobotMove() {
        setMoveForward(new MoveForward(getGame()));
        setMoveBack(new MoveBack(getGame()));
    }

    @Override
    public Integer getSolutionCreatedOrder() {
        return 1;
    }
}
