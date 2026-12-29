package fast;

import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;
import game.gamerepo.player.robot.solution.second.fast.FastSecondSolver;
import org.junit.jupiter.api.Test;
import game.RunMapType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Beklenen sayilar mevcut 2. cozumun ve bagimsiz brute-force'un buldugu sayilardir. */
class FastSecondSolverTest {

    private static BitboardSolver.Result solve(int rows, int cols, RunMapType type) {
        return new FastSecondSolver(rows, cols, type).solve();
    }

    @Test
    void fiveByFiveAll() {
        BitboardSolver.Result r = solve(5, 5, RunMapType.ALL);
        assertEquals(12_400, r.totalSolved());
        assertEquals(12_400, r.wholeBoardTotal());
        assertEquals(25, r.squares().size());
        assertEquals(248_552, r.totalBackStep());
        assertEquals(497_128, r.totalStep());
    }

    @Test
    void fiveByFiveUniqueMultipliersGiveWholeBoard() {
        BitboardSolver.Result r = solve(5, 5, RunMapType.UNIQUE);
        assertEquals(2_816, r.totalSolved());
        assertEquals(12_400, r.wholeBoardTotal());
    }

    @Test
    void sixBySixUnique() {
        BitboardSolver.Result r = solve(6, 6, RunMapType.UNIQUE);
        assertEquals(1_421_678, r.totalSolved());
        assertEquals(8_250_272, r.wholeBoardTotal());
    }

    @Test
    void rectangleIgnoresUnique() {
        BitboardSolver.Result r = solve(5, 6, RunMapType.UNIQUE);
        assertEquals(RunMapType.ALL, r.runMapType());
        assertEquals(113_456, r.totalSolved());
    }

    @Test
    void singleSquareIsOneSolution() {
        assertEquals(1, solve(1, 1, RunMapType.ALL).totalSolved());
    }

    @Test
    void moreThan64SquaresIsRejected() {
        assertTrue(FastSecondSolver.supports(8, 8));
        assertFalse(FastSecondSolver.supports(8, 9));
        assertThrows(IllegalArgumentException.class, () -> new FastSecondSolver(9, 9, RunMapType.ALL));
    }
}
