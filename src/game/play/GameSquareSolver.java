package game.play;

import game.Game;
import game.RunMapType;
import game.gamerepo.player.Score;
import game.gamerepo.player.robot.Robot;
import game.gamerepo.player.robot.solution.BaseSolution;
import game.location.Direction;
import game.move.StartSquares;
import game.play.checkpoint.SolverState;
import game.play.checkpoint.SquareRun;
import game.play.checkpoint.SquareWatcher;
import persistence.checkpoint.GameStateCodec;

import java.util.function.Function;

/** 1. ve 2. cozumle tek bir baslangic karesini, checkpoint alarak cozer. Hamle kurallari {@link PlayGame} ile ayni. */
public final class GameSquareSolver {

    /** Cozum gelmese de bu kadar turda bir {@link SquareWatcher}'a sorulur; her turda sormak pahali olurdu. */
    private static final long ASK_MASK = (1L << 14) - 1;

    private final int rows;
    private final int cols;
    private final Function<Game, BaseSolution> solution;

    public GameSquareSolver(int rows, int cols, Function<Game, BaseSolution> solution) {
        this.rows = rows;
        this.cols = cols;
        this.solution = solution;
    }

    public SquareRun solveSquare(int x, int y, SolverState from, SquareWatcher watcher) {
        Game game = new Game(rows, cols);
        game.setRunMapType(RunMapType.ALL);
        Robot player = new Robot();
        player.setGame(game);
        player.setSolution(solution.apply(game));
        if (from == null) {
            new StartSquares(game).placePlayerAt(x, y);
        } else {
            GameStateCodec.restore(game, from);
        }
        Score score = player.getScore();
        int squareCount = game.getModel().getTotalSquareCount();
        ProgressLogger progress = new ProgressLogger(game, score.getTotalGameFinishedScore());

        while (true) {
            Direction direction = player.getInput();
            if (direction == Direction.BACK && player.getStep() == 1) {
                return new SquareRun(true, GameStateCodec.capture(game));
            }
            game.increaseRoundCounter();
            player.play(direction);

            boolean solved = player.getStep() == squareCount;
            if (solved) {
                score.increaseTotalGameFinishedScore();
                progress.onSolution(score.getTotalGameFinishedScore());
            }
            progress.onRound(game.getRoundCounter(), score.getTotalGameFinishedScore());
            if ((solved || (game.getRoundCounter() & ASK_MASK) == 0) && watcher.isDue(score.getTotalGameFinishedScore())) {
                if (watcher.save(() -> GameStateCodec.capture(game))) {
                    return new SquareRun(false, GameStateCodec.capture(game));
                }
            }
        }
    }
}
