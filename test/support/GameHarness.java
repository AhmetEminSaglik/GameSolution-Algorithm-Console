package support;

import game.Game;
import game.RunMapType;
import game.gamerepo.player.Score;
import game.gamerepo.player.robot.Robot;
import game.gamerepo.player.robot.solution.first.FirstSolution_Combination;
import game.gamerepo.player.robot.solution.second.SecondSolution_CalculateForwardAvailableWays;
import game.play.PlayGame;

import persistence.NoOpSolutionSink;
import persistence.SolutionSink;
import persistence.checkpoint.CheckpointRecorder;
import print.PrintAble;

import java.io.OutputStream;
import java.io.PrintStream;

/**
 * Oyunu menu / Scanner olmadan, kod icinden calistiran test yardimcisi.
 *
 * System.out bastirilir ve rapor dosyasi yazilmaz.
 */
public final class GameHarness {

    public static final int FIRST_SOLUTION = 1;
    public static final int SECOND_SOLUTION = 2;

    private GameHarness() {
    }

    public record Result(long totalSolved, long wholeBoardTotal, long roundCounter, long dummyBackStep, long totalBackStep) {
        @Override
        public String toString() {
            return "solved=" + totalSolved + " rounds=" + roundCounter
                    + " dummyBack=" + dummyBackStep + " totalBack=" + totalBackStep;
        }
    }

    public static Result runRobot(int edge, int solutionOrder, RunMapType runMapType) {
        return runRobot(edge, edge, solutionOrder, runMapType);
    }

    public static Result runRobot(int rows, int cols, int solutionOrder, RunMapType runMapType) {
        Game game = robotGame(rows, cols, solutionOrder, runMapType);
        play(game, new NoOpSolutionSink());
        Score s = game.getPlayer().getScore();
        return new Result(
                s.getTotalGameFinishedScore(),
                s.getWholeBoardTotal(),
                game.getRoundCounter(),
                s.getCounterOfDummyBackMove(),
                s.getCounterTotalBackStep());
    }

    /** Oynanmaya hazir robot oyunu (Main'deki kurulumun aynisi, menusuz). */
    public static Game robotGame(int rows, int cols, int solutionOrder, RunMapType runMapType) {
        Game game = new Game(rows, cols);
        game.setRunMapType(runMapType);
        Robot robot = new Robot();
        robot.setGame(game);
        robot.setSolution(solutionOrder == FIRST_SOLUTION
                ? new FirstSolution_Combination(game)
                : new SecondSolution_CalculateForwardAvailableWays(game));
        robot.setPrintableFileScore(PrintAble.NONE);
        robot.setPrintableFileTotalScoreCount(PrintAble.NONE);
        return game;
    }

    /** Oyunu konsol ciktisi olmadan sonuna kadar oynatir. */
    public static void play(Game game, SolutionSink sink) {
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        try {
            new PlayGame(game, sink, CheckpointRecorder.NONE).playGame();
        } finally {
            System.setOut(originalOut);
        }
    }
}
