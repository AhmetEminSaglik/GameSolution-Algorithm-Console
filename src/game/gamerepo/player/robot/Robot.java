package game.gamerepo.player.robot;

import game.Game;
import game.gameover.RobotGameOver;
import game.gamerepo.player.Player;
import game.gamerepo.player.robot.solution.BaseSolution;
import game.location.Direction;
import game.move.fundamental.MoveBack;
import game.move.fundamental.MoveForward;
import game.play.PlayerMove;
import game.rule.BaseGameRule;
import print.FileWriteProcess;


public class Robot extends Player {
    private BaseSolution solution;

    public Robot() {
        printAbleEveryStep = false;
    }


    @Override
    public String getSolutionName() {
        return getSolution().getClass().getSimpleName();
    }

    public BaseSolution getSolution() {
        return solution;
    }

    public void setSolution(BaseSolution solution) {
        this.solution = solution;

        setName(solution.getSolutionFileName());
        setPlayerMove();
        initSolutionFiles();
    }

    private void initSolutionFiles() {
        printableFileScore = new FileWriteProcess("FileScore", getSolution().getSolutionFileName() + "_Completed");
        printableFileTotalScoreCount = new FileWriteProcess("FileTotalScoreCount", getSolution().getSolutionFileName() + "_EverySingleSquareTotalValue");
    }

    @Override
    public BaseGameRule getGameRule() {
        if (gameRule == null) {
            gameRule = new BaseGameRule(new RobotGameOver(getGame()));
        }
        return gameRule;
    }

    @Override
    public void updateVisitedDirection(boolean sealOrUnseal, int step, Direction direction) {
        assert (getStep() > 1) : getClass().getName() + " >>> ADIM SAYISI " + getStep() + " GELDI";
        getVisitedDirections()[step][direction.ordinal()] = sealOrUnseal;
    }

    @Override
    public void setPlayerMove() {
        playerMove = new PlayerMove(new MoveForward(game, solution), new MoveBack(game, solution));
    }

    @Override
    public boolean isPrintableStepSituation() {
        return printAbleEveryStep;
    }
}
