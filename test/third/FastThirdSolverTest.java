package third;

import game.RunMapType;
import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;
import game.gamerepo.player.robot.solution.third.FastThirdSolver;
import game.gamerepo.player.robot.solution.third.ThirdSolver;
import game.play.checkpoint.SolverState;
import game.play.checkpoint.SquareRun;
import game.play.checkpoint.SquareWatcher;
import org.junit.jupiter.api.Test;

import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 3h sadece cozumsuz dallari keser: kare kare sayilar 3 ile ayni, cikmaz sokak daha az olmali. */
class FastThirdSolverTest {

    private static BitboardSolver.Result assertSameSolutions(int rows, int cols, RunMapType type) {
        BitboardSolver.Result third = new ThirdSolver(rows, cols, type, false).solve();
        BitboardSolver.Result fast = new FastThirdSolver(rows, cols, type).solve();
        assertEquals(third.squares(), fast.squares(), rows + "x" + cols);
        assertTrue(fast.totalStep() <= third.totalStep());
        return fast;
    }

    @Test
    void everyBoardUpToThirtySquares() {
        for (int rows = 1; rows <= 10; rows++) {
            for (int cols = 1; rows * cols <= 30 && cols <= 10; cols++) {
                assertSameSolutions(rows, cols, RunMapType.ALL);
            }
        }
    }

    @Test
    void knownTotals() {
        assertEquals(12_400, assertSameSolutions(5, 5, RunMapType.ALL).totalSolved());
        assertEquals(8_250_272, assertSameSolutions(6, 6, RunMapType.UNIQUE).wholeBoardTotal());
    }

    /** Hafiza kaydedilmedigi icin devamda adim sayisi biraz degisebilir ama cozum sayisi degismemeli. */
    @Test
    void resumedSquareKeepsEverySolution() {
        long expected = new ThirdSolver(6, 6, RunMapType.UNIQUE, false).solve().squares().get(0).solutions();
        SquareRun run = new FastThirdSolver(6, 6, RunMapType.ALL).solveSquare(0, 0, null, 14, stopAfter(20_000));
        int stops = 0;
        while (!run.finished()) {
            stops++;
            run = new FastThirdSolver(6, 6, RunMapType.ALL).solveSquare(0, 0, run.state(), 14, stopAfter(20_000));
        }
        assertEquals(expected, run.state().solutions());
        assertTrue(stops > 5, "durma sayisi " + stops);
    }

    private static SquareWatcher stopAfter(long questions) {
        return new SquareWatcher() {
            private long asked;

            @Override
            public boolean isDue(long solutions) {
                return ++asked >= questions;
            }

            @Override
            public boolean save(Supplier<SolverState> state) {
                return true;
            }
        };
    }
}
