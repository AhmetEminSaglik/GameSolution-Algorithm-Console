package batch;

import game.play.checkpoint.SolverState;
import game.play.checkpoint.SquareRun;
import game.play.checkpoint.SquareWatcher;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Nerede kesilirse kesilsin, devam eden kare hic kesilmemis kareyle ayni sayilari vermeli. */
class SquareResumeTest {

    private static final SquareWatcher NEVER = watcher(Long.MAX_VALUE);

    /** Her {@code stopAt}. soruda durdurur. */
    private static SquareWatcher watcher(long stopAt) {
        return new SquareWatcher() {
            private long asked;

            @Override
            public boolean isDue(long solutions) {
                return ++asked >= stopAt;
            }

            @Override
            public boolean save(Supplier<SolverState> state) {
                return true;
            }
        };
    }

    private static void assertSameCounts(SolverState expected, SolverState actual) {
        assertEquals(expected.solutions(), actual.solutions());
        assertEquals(expected.steps(), actual.steps());
        assertEquals(expected.backSteps(), actual.backSteps());
        assertEquals(expected.dummyBackSteps(), actual.dummyBackSteps());
    }

    @ParameterizedTest
    @EnumSource(BatchAlgorithm.class)
    void stoppedAgainAndAgain(BatchAlgorithm algorithm) {
        int stops = 0;
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y <= x; y++) {
                SolverState expected = algorithm.solve(5, x, y, null, true, NEVER).state();
                for (long stopAt : new long[]{1, 2, 37}) {
                    SquareRun run = algorithm.solve(5, x, y, null, true, watcher(stopAt));
                    while (!run.finished()) {
                        stops++;
                        run = algorithm.solve(5, x, y, run.state(), true, watcher(stopAt));
                    }
                    if (algorithm == BatchAlgorithm.THIRD_FAST) {
                        // Cozumsuz durum hafizasi kaydedilmez: devamda birkac cikmaz dal yeniden gezilebilir.
                        assertEquals(expected.solutions(), run.state().solutions());
                    } else {
                        assertSameCounts(expected, run.state());
                    }
                }
            }
        }
        assertTrue(stops > 100, "durma sayisi " + stops);
    }

    /** Buyuk tahta bitmez; ayni adimdaki iki durum karsilastirilir: biri hic durmadan gelmis, digeri yolda kesilip surmus. */
    @ParameterizedTest
    @CsvSource({"FIRST,8", "SECOND,8", "SECOND_FAST,8", "THIRD,8", "THIRD_GROUPS,8", "SECOND,9", "THIRD,9", "THIRD,10"})
    void hugeBoardResumesOnTheSameTrack(BatchAlgorithm algorithm, int size) {
        List<SolverState> seen = new ArrayList<>();
        SquareWatcher collect = new SquareWatcher() {
            @Override
            public boolean isDue(long solutions) {
                return true;
            }

            @Override
            public boolean save(Supplier<SolverState> state) {
                seen.add(state.get());
                return seen.size() == 60;
            }
        };
        algorithm.solve(size, 3, 2, null, false, collect);
        SquareRun run = algorithm.solve(size, 3, 2, null, false, watcher(20));
        run = algorithm.solve(size, 3, 2, run.state(), false, watcher(1));
        while (run.state().steps() < seen.get(59).steps()) {
            run = algorithm.solve(size, 3, 2, run.state(), false, watcher(1));
        }
        assertSameCounts(seen.get(59), run.state());
        assertArrayEquals(seen.get(59).path(), run.state().path());
    }

    /** Kare kare toplam, kesintisiz kosunun bilinen sayilarini vermeli (gecisler: kare sayisi - 1 adim). */
    @ParameterizedTest
    @CsvSource({"FIRST,4809736,2404856,603928", "SECOND,1023656,511816,83076", "THIRD,497128,248552,24368",
            "SECOND_FAST,497128,248552,24368", "THIRD_GROUPS,413848,206912,16328"})
    void sumOfSquaresMatchesWholeRun(BatchAlgorithm algorithm, long steps, long backSteps, long dummy) {
        long[] sum = new long[4];
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 5; y++) {
                SolverState s = algorithm.solve(5, x, y, null, false, NEVER).state();
                sum[0] += s.solutions();
                sum[1] += s.steps();
                sum[2] += s.backSteps();
                sum[3] += s.dummyBackSteps();
            }
        }
        assertEquals(12_400, sum[0]);
        assertEquals(steps, sum[1] + 24);
        assertEquals(backSteps, sum[2]);
        assertEquals(dummy, sum[3]);
    }
}
