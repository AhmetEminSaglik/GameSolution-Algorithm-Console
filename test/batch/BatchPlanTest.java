package batch;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BatchPlanTest {

    private static List<String> plan(String... args) {
        BatchOptions o = BatchOptions.parse(args);
        return BatchJob.plan(o.algorithms(), o.sizes(), o.types()).stream()
                .map(j -> j.algorithm().key() + ":" + j.size() + ":" + j.runMapType()).toList();
    }

    @Test
    void newestAlgorithmFirstAndEachBoardFinishedBeforeTheNext() {
        assertEquals(List.of(
                "3:5:UNIQUE", "3:5:ALL", "3:6:UNIQUE", "3:6:ALL", "3:7:UNIQUE", "3:7:ALL",
                "2:5:UNIQUE", "2:5:ALL", "2:6:UNIQUE", "2:6:ALL", "2:7:UNIQUE", "2:7:ALL",
                "1:5:UNIQUE", "1:5:ALL", "1:6:UNIQUE", "1:6:ALL", "1:7:UNIQUE", "1:7:ALL"), plan("--batch"));
    }

    @Test
    void selectionAndErrors() {
        assertEquals(List.of("3m:8:UNIQUE"), plan("--batch", "--algo=3m", "--grid=8x8", "--map=unique"));
        assertThrows(IllegalArgumentException.class, () -> plan("--grid=9"));
        assertThrows(IllegalArgumentException.class, () -> plan("--grid=5x6"));
        assertThrows(IllegalArgumentException.class, () -> plan("--algo=4"));
        assertThrows(IllegalArgumentException.class, () -> plan("--mpa=all"));
    }

    @Test
    void durationText() {
        assertEquals("0,227 saniye", BatchResult.durationText(227));
        assertEquals("24 dakika 49 saniye", BatchResult.durationText(1_488_942));
        assertEquals("785 saat 15 dakika 30 saniye", BatchResult.durationText((785 * 3600 + 15 * 60 + 30) * 1000L));
    }
}
