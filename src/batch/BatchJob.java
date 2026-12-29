package batch;

import game.RunMapType;

import java.util.ArrayList;
import java.util.List;

/**
 * Siradaki bir is: bir algoritma, bir kare tahta, UNIQUE ya da ALL.
 *
 * @param limitMs bu algoritmanin bu tahtadaki toplam cozme suresi siniri; dolunca siradaki ise gecilir
 */
record BatchJob(BatchAlgorithm algorithm, int size, RunMapType runMapType, long limitMs) {

    static final long NO_LIMIT = Long.MAX_VALUE;
    /** 8x8'den itibaren kosu yillar surebilir: UNIQUE yeter, tum tahta carpanlarla cikar. */
    private static final int HUGE_SIZE = 8;

    record StartSquare(int x, int y, int multiplier) {
    }

    boolean isLimited() {
        return limitMs != NO_LIMIT;
    }

    List<StartSquare> squares() {
        List<StartSquare> squares = new ArrayList<>();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int multiplier = runMapType.multiplier(size, x, y);
                if (multiplier > 0) {
                    squares.add(new StartSquare(x, y, multiplier));
                }
            }
        }
        return squares;
    }

    /** Kac cozumde bir checkpoint; cozum seyrekse ayrica sureye bakilir (bkz. {@link CheckpointKeeper}). */
    long solutionInterval() {
        return switch (size) {
            case 5 -> 1;
            case 6 -> 100_000;
            case 7 -> 1_000_000;
            case 8 -> 100_000_000;
            default -> 1_000_000_000;
        };
    }

    /** Tarama tipleri art arda kosar: UNIQUE'te biten kareler ALL'da yeniden cozulmez. */
    static List<BatchJob> of(BatchAlgorithm algorithm, int size, long limitMs, List<RunMapType> types) {
        return types.stream()
                .filter(type -> size < HUGE_SIZE || type != RunMapType.ALL || !types.contains(RunMapType.UNIQUE))
                .map(type -> new BatchJob(algorithm, size, type, limitMs)).toList();
    }

    @Override
    public String toString() {
        return size + "x" + size + " " + runMapType + ", algoritma " + algorithm.key();
    }
}
