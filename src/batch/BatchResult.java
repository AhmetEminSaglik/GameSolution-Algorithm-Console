package batch;

import java.time.OffsetDateTime;

/** {@code batch_result} satiri: bitmis bir isin istatistigi. */
record BatchResult(String algorithm, int size, String runMapType, int squareCount,
                   long visitedSolutions, long totalSolutions, long steps, long backSteps, long dummyBackSteps,
                   long solveMs, String solveText, long saveMs, long checkpointRows, int restartCount,
                   String machine, OffsetDateTime startedAt, OffsetDateTime finishedAt) {

    String map() {
        return size + "x" + size;
    }

    /** "785 saat 15 dakika 30 saniye"; bir dakikadan kisaysa "0,227 saniye". */
    static String durationText(long ms) {
        if (ms < 60_000) {
            return ms / 1000 + "," + String.format("%03d", ms % 1000) + " saniye";
        }
        long seconds = Math.round(ms / 1000.0);
        long hours = seconds / 3600;
        return (hours > 0 ? hours + " saat " : "") + seconds / 60 % 60 + " dakika " + seconds % 60 + " saniye";
    }
}
