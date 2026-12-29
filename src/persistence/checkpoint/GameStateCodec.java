package persistence.checkpoint;

import game.Game;
import game.gamerepo.player.robot.Robot;
import game.gamerepo.player.robot.solution.second.SecondSolution_CalculateForwardAvailableWays;
import game.location.Direction;
import game.play.checkpoint.SolverState;

import java.util.Arrays;

/** 1. ve 2. cozumun oyun durumunu {@link SolverState}'e cevirir ve geri yukler. */
public final class GameStateCodec {

    private GameStateCodec() {
    }

    static boolean hasExitMemory(Game game) {
        return game.getPlayer() instanceof Robot robot
                && robot.getSolution() instanceof SecondSolution_CalculateForwardAvailableWays;
    }

    public static SolverState capture(Game game) {
        Algo2Snapshot s = Algo2Snapshot.capture(game);
        return new SolverState(Arrays.copyOf(s.path(), s.step()),
                new SolverState.GameMemory(s.visitedDirs(), s.exitSituation() == 1, s.oneWayList(), s.lockedBackLose()),
                s.totalSolved(), s.roundCounter(), s.totalBackStep(), s.dummyBackMove());
    }

    /** {@code game} yeni kurulmus olmali. */
    public static void restore(Game game, SolverState state) {
        SolverState.GameMemory memory = state.memory();
        Algo2StateRestorer.restore(game, new Algo2CheckpointRow(state.solutions(),
                game.getModel().getRowCount(), game.getModel().getColCount(), 0, 1,
                state.path().length, Direction.COUNT, state.path(), memory.visitedDirections(),
                memory.exitLocated() ? 1 : 0, memory.oneWayList(),
                state.steps(), 0, state.solutions(), 0,
                state.backSteps(), state.dummyBackSteps(), memory.lockedBackLose()));
    }
}
