package third;

import game.RunMapType;
import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;
import game.gamerepo.player.robot.solution.second.fast.FastSecondSolver;
import game.gamerepo.player.robot.solution.third.ThirdSolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Grup ve mavi kurallari hamleyi azaltabilir ama hicbir cozumu silmemeli. */
class ThirdSolverTest {

    private static BitboardSolver.Result solve(int rows, int cols, RunMapType type, boolean groupRules) {
        return new ThirdSolver(rows, cols, type, groupRules).solve();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void fiveByFiveEverySquareMatchesSecondSolution(boolean groupRules) {
        BitboardSolver.Result r = solve(5, 5, RunMapType.ALL, groupRules);
        assertEquals(12_400, r.totalSolved());
        assertEquals(new FastSecondSolver(5, 5, RunMapType.ALL).solve().squares(), r.squares());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void sixBySixUnique(boolean groupRules) {
        BitboardSolver.Result r = solve(6, 6, RunMapType.UNIQUE, groupRules);
        assertEquals(1_421_678, r.totalSolved());
        assertEquals(8_250_272, r.wholeBoardTotal());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rectangleAndSingleSquare(boolean groupRules) {
        assertEquals(113_456, solve(5, 6, RunMapType.ALL, groupRules).totalSolved());
        assertEquals(1, solve(1, 1, RunMapType.ALL, groupRules).totalSolved());
    }

    /** Temel kural 2h ile ayni dallari gezer; sadece kurala bakmanin maliyeti duser. */
    @Test
    void baseRuleTakesSameStepsAsFastSecond() {
        BitboardSolver.Result fast = new FastSecondSolver(5, 5, RunMapType.ALL).solve();
        BitboardSolver.Result third = solve(5, 5, RunMapType.ALL, false);
        assertEquals(fast.totalStep(), third.totalStep());
        assertEquals(fast.deadEnds(), third.deadEnds());
        assertTrue(solve(5, 5, RunMapType.ALL, true).totalStep() < third.totalStep());
    }
}
