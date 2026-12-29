package third;

import game.RunMapType;
import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;
import game.gamerepo.player.robot.solution.third.ThirdSolver;
import game.gamerepo.player.robot.solution.third.WideThirdSolver;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Iki long'lu surum, tek long'lu 3. algoritmayla kare kare ayni cozum ve sayaclari vermeli. */
class WideThirdSolverTest {

    private static void assertSame(int rows, int cols, RunMapType type) {
        BitboardSolver.Result expected = new ThirdSolver(rows, cols, type, false).solve();
        BitboardSolver.Result actual = new WideThirdSolver(rows, cols, type).solve();
        assertEquals(expected.squares(), actual.squares());
        assertEquals(expected.totalStep(), actual.totalStep());
        assertEquals(expected.totalBackStep(), actual.totalBackStep());
        assertEquals(expected.deadEnds(), actual.deadEnds());
    }

    @Test
    void sameAsThirdSolver() {
        for (int rows = 1; rows <= 6; rows++) {
            for (int cols = 1; cols <= 5; cols++) {
                assertSame(rows, cols, RunMapType.ALL);
            }
        }
        assertSame(6, 6, RunMapType.UNIQUE);
    }
}
