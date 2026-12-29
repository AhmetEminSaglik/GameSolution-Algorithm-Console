package game.play;

import game.Game;
import print.NumberText;

import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Uzun kosularda "hizli mi yavas mi gidiyor" gorulsun diye konsola ilerleme basar:
 * her {@code solutionInterval} cozumde bir; o kadar surede cozum gelmezse en gec
 * yaklasik {@link #MAX_SILENCE_NANOS} sonra. Sadece konsol, cozucunun state'ine dokunmaz.
 */
public class ProgressLogger {

    /** PlayGame kosularinda kac cozumde bir satir basilsin. */
    private static final long DEFAULT_SOLUTION_INTERVAL = 100_000;
    /** Bu kadar sure hic satir basilmadiysa cozum sayisina bakmadan bas. */
    private static final long MAX_SILENCE_NANOS = 30_000_000_000L;
    /** Saate her turda bakmak pahali; 2^20 (~1 milyon) turda bir bakilir. */
    private static final long CLOCK_CHECK_MASK = (1L << 20) - 1;

    private final long solutionInterval;
    private final LongSupplier steps;
    private final LongSupplier backSteps;
    /** Cozum bulmadan donulen dal sayisi (dalin sadece ilk geri adimi sayilir). */
    private final LongSupplier dummyBackSteps;
    private final Supplier<String> startSquare;
    private final long startNanos = System.nanoTime();
    private final long startSolutionIndex;
    private long lastNanos = startNanos;
    private long lastSolutionIndex;
    /** Kosunun kacinci ilerleme satiri; her kosuda 1'den baslar. */
    private int lineNumber;

    /** {@code startSolutionIndex}: checkpoint'ten devamda baslangic degeri; hiz sadece bu oturumdan hesaplanir. */
    ProgressLogger(Game game, long startSolutionIndex) {
        this(DEFAULT_SOLUTION_INTERVAL, startSolutionIndex, game::getRoundCounter,
                () -> game.getPlayer().getScore().getCounterTotalBackStep(),
                () -> game.getPlayer().getScore().getCounterOfDummyBackMove(), () -> startSquareOf(game));
    }

    /** Game kullanmayan cozuculer icin: sayaclar sadece satir basilirken okunur. */
    public ProgressLogger(long solutionInterval, long startSolutionIndex,
                          LongSupplier steps, LongSupplier backSteps, LongSupplier dummyBackSteps,
                          Supplier<String> startSquare) {
        this.solutionInterval = solutionInterval;
        this.steps = steps;
        this.backSteps = backSteps;
        this.dummyBackSteps = dummyBackSteps;
        this.startSquare = startSquare;
        this.startSolutionIndex = startSolutionIndex;
        this.lastSolutionIndex = startSolutionIndex;
    }

    public void onSolution(long solutionIndex) {
        if (solutionIndex % solutionInterval == 0) {
            print(solutionIndex, System.nanoTime());
        }
    }

    public void onRound(long round, long solutionIndex) {
        if ((round & CLOCK_CHECK_MASK) == 0) {
            long now = System.nanoTime();
            if (now - lastNanos >= MAX_SILENCE_NANOS) {
                print(solutionIndex, now);
            }
        }
    }

    private void print(long solutionIndex, long now) {
        System.out.println(++lineNumber + "-[ilerleme] cozum=" + NumberText.of(solutionIndex)
                + " | sure=" + formatDuration(now - startNanos)
                + " | hiz=" + perSecond(solutionIndex - startSolutionIndex, now - startNanos) + " cozum/sn"
                + " (son aralik " + perSecond(solutionIndex - lastSolutionIndex, now - lastNanos) + ")"
                + " | hamle=" + NumberText.of(steps.getAsLong())
                + " | dummy=" + NumberText.of(dummyBackSteps.getAsLong())
                + " | geri=" + NumberText.of(backSteps.getAsLong())
                + " | baslangic karesi=" + startSquare.get());
        lastNanos = now;
        lastSolutionIndex = solutionIndex;
    }

    private String perSecond(long count, long nanos) {
        return NumberText.of(Math.round(count * 1e9 / Math.max(1, nanos)));
    }

    private static String formatDuration(long nanos) {
        long seconds = nanos / 1_000_000_000L;
        return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private static String startSquareOf(Game game) {
        int cell = game.getModel().cellAtStep(1);
        int cols = game.getModel().getColCount();
        return "(" + cell / cols + "," + cell % cols + ")";
    }
}
