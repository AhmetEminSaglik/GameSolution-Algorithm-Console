package batch;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BatchPlanTest {

    private static List<String> plan(String... args) {
        return BatchOptions.parse(args).jobs().stream()
                .map(j -> j.algorithm().key() + ":" + j.size() + ":" + j.runMapType()
                        + (j.isLimited() ? "@" + j.limitMs() / 1000 : "")).toList();
    }

    @Test
    void defaultOrder() {
        assertEquals(List.of(
                "3h:5:UNIQUE", "3h:5:ALL", "3h:6:UNIQUE", "3h:6:ALL",
                "3:5:UNIQUE", "3:5:ALL", "3:6:UNIQUE", "3:6:ALL",
                "2:5:UNIQUE", "2:5:ALL", "2:6:UNIQUE", "2:6:ALL",
                "1:5:UNIQUE", "1:5:ALL", "1:6:UNIQUE", "1:6:ALL",
                "3h:7:UNIQUE", "3h:7:ALL", "3:7:UNIQUE", "3:7:ALL", "2:7:UNIQUE", "2:7:ALL",
                "3:10:UNIQUE@86400", "2:9:UNIQUE@86400", "1:7:UNIQUE@86400", "1:7:ALL@86400",
                "3h:8:UNIQUE", "3:8:UNIQUE", "3:9:UNIQUE", "2:8:UNIQUE"), plan("--batch"));
    }

    @Test
    void selectionAndErrors() {
        assertEquals(List.of("3m:8:UNIQUE@90"), plan("--plan= 8x8:3m@90s ", "--map=unique"));
        assertEquals(List.of("3:8:ALL"), plan("--plan=8:3", "--map=all"));
        for (String bad : List.of("11:3", "5x6:3", "5:4", "9:2h", "9:3h", "10:3m", "7", "7:3@", "7:3@1g", "7:3@0h", "7@1h:3", "7:3:2", "")) {
            assertThrows(IllegalArgumentException.class, () -> plan("--plan=" + bad), bad);
        }
        assertThrows(IllegalArgumentException.class, () -> plan("--grid=5"));
    }

    @Test
    void durationText() {
        assertEquals("0,227 saniye", BatchResult.durationText(227));
        assertEquals("24 dakika 49 saniye", BatchResult.durationText(1_488_942));
        assertEquals("785 saat 15 dakika 30 saniye", BatchResult.durationText((785 * 3600 + 15 * 60 + 30) * 1000L));
    }
}
