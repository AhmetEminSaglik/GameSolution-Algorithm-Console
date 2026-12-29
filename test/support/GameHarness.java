package support;

import game.Game;
import game.RunMapType;
import game.gamerepo.BuildGame;
import game.gamerepo.player.Score;
import game.gamerepo.player.robot.Robot;
import game.gamerepo.player.robot.solution.BaseSolution;
import game.gamerepo.player.robot.solution.first.FirstSolution_Combination;
import game.gamerepo.player.robot.solution.second.SecondSolution_CalculateForwardAvailableWays;
import game.play.PlayGame;
import game.play.input.robot.RobotInput;

import persistence.NoOpSolutionSink;
import persistence.SolutionSink;
import print.PrintAble;

import java.io.OutputStream;
import java.io.PrintStream;

/**
 * Oyunu menu / Scanner olmadan, kod icinden calistiran test yardimcisi.
 * {@code Main.main}'in Robot yolunu birebir tekrarlar (BuildGame -> createGame
 * -> Robot+Solution baglama -> createVisitedArea -> PlayGame.playGame).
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

    /** Rapor dosyasi yazmayan cikti: test kosusu rapor/ klasorunu kirletmesin. */
    private static final PrintAble NO_FILE = new PrintAble() {
        @Override public void write(String text) { }
        @Override public void append(String text) { }
    };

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
        BuildGame build = new BuildGame(rows, cols);
        Game game = build.createGame();
        game.setRunMapType(runMapType);
        Robot robot = new Robot();
        robot.setGame(game);
        BaseSolution solution = (solutionOrder == FIRST_SOLUTION)
                ? new FirstSolution_Combination(game)
                : new SecondSolution_CalculateForwardAvailableWays(game);
        robot.setSolution(solution);
        robot.setIPlayerInput(new RobotInput(robot.getSolution(), game));
        robot.setPrintableFileScore(NO_FILE);
        robot.setPrintableFileTotalScoreCount(NO_FILE);
        build.createVisitedArea();
        return game;
    }

    /** Oyunu konsol ciktisi olmadan sonuna kadar oynatir. */
    public static void play(Game game, SolutionSink sink) {
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        try {
            new PlayGame(game, sink).playGame();
        } finally {
            System.setOut(originalOut);
        }
    }
}
