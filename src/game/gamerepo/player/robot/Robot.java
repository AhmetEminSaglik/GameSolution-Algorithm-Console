package game.gamerepo.player.robot;

import game.gameover.RobotGameOver;
import game.gamerepo.player.Player;
import game.gamerepo.player.robot.solution.BaseSolution;
import game.play.input.robot.RobotInput;
import print.FileWriteProcess;

/** Hamlelerine bir {@link BaseSolution} karar veren oyuncu. */
public class Robot extends Player {

    private BaseSolution solution;

    public BaseSolution getSolution() {
        return solution;
    }

    /** {@code setGame}'den sonra cagrilmali. */
    public void setSolution(BaseSolution solution) {
        this.solution = solution;
        gameOver = new RobotGameOver(game);
        buildMoves(solution);
        setIPlayerInput(new RobotInput(solution, game));
        printableFileScore = new FileWriteProcess("FileScore", solution.getSolutionFileName() + "_Completed");
        printableFileTotalScoreCount = new FileWriteProcess("FileTotalScoreCount",
                solution.getSolutionFileName() + "_EverySingleSquareTotalValue");
    }

    @Override
    public String getSolutionName() {
        return solution.getClass().getSimpleName();
    }
}
