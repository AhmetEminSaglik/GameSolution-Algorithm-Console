package game.gamerepo.player.robot;

import game.gameover.RobotGameOver;
import game.gamerepo.player.Player;
import game.gamerepo.player.robot.solution.BaseSolution;
import game.play.input.robot.RobotInput;
import game.play.report.SquareTotalsFile;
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
        printableFileTotalScoreCount = SquareTotalsFile.of(String.valueOf(solution.getSolutionCreatedOrder()),
                game.getModel().getGameMapAreaName(), () -> game.getRunMapType()
                        + (game.isResumed() ? " | checkpoint'ten devam, ilk karenin sayisi eksik" : ""));
    }

    @Override
    public String getSolutionName() {
        return solution.getClass().getSimpleName();
    }
}
