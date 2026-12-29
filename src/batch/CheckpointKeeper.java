package batch;

import game.play.checkpoint.SolverState;
import game.play.checkpoint.SquareWatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Bir karenin checkpoint'lerini alir: belli cozum sayisinda bir, cozum seyrekse en gec 10 dakikada bir.
 * Isin suresi dolunca son checkpoint'i yazip cozucuyu durdurur.
 * Kayit icin gecen sure cozme suresinden ayri tutulur.
 */
final class CheckpointKeeper implements SquareWatcher {

    private static final long MAX_GAP_NANOS = TimeUnit.MINUTES.toNanos(10);
    /** 5x5'te her cozum bir satir; tek tek commit etmek yavas, topluca yazilir. */
    private static final long FLUSH_NANOS = TimeUnit.SECONDS.toNanos(5);
    private static final int FLUSH_ROWS = 1000;
    private static final long RETRY_MS = 30_000;

    private final BatchStore store;
    private final SquareKey key;
    private final long solutionInterval;
    private final long timeLeftNanos;
    private final BooleanSupplier stopRequested;
    private final long previousSolveNanos;
    private final long startNanos = System.nanoTime();

    private final List<StoredCheckpoint> waiting = new ArrayList<>();
    private boolean timeUp;
    private long saveNanos;
    private long savedNanosBefore;
    private long lastIntervalNo;
    private long lastSaveNanos = startNanos;
    private long lastFlushNanos = startNanos;

    CheckpointKeeper(BatchStore store, SquareKey key, StoredCheckpoint from, long solutionInterval, long timeLeftMs,
                     BooleanSupplier stopRequested) {
        this.store = store;
        this.key = key;
        this.solutionInterval = solutionInterval;
        this.timeLeftNanos = TimeUnit.MILLISECONDS.toNanos(timeLeftMs);     // sinirsizda Long.MAX_VALUE kalir
        this.stopRequested = stopRequested;
        this.previousSolveNanos = TimeUnit.MILLISECONDS.toNanos(from.solveMs());
        this.savedNanosBefore = TimeUnit.MILLISECONDS.toNanos(from.saveMs());
        this.lastIntervalNo = from.state() == null ? 0 : from.state().solutions() / solutionInterval;
    }

    @Override
    public boolean isDue(long solutions) {
        if (solutions / solutionInterval != lastIntervalNo || stopRequested.getAsBoolean()) {
            return true;
        }
        long now = System.nanoTime();
        return now - lastSaveNanos >= MAX_GAP_NANOS || solvedNanos(now) >= timeLeftNanos;
    }

    @Override
    public boolean save(Supplier<SolverState> state) {
        long before = System.nanoTime();
        StoredCheckpoint checkpoint = at(before, state.get());
        waiting.add(checkpoint);
        lastIntervalNo = checkpoint.state().solutions() / solutionInterval;
        timeUp = solvedNanos(before) >= timeLeftNanos;
        if (timeUp) {
            flushUntilWritten();
            return true;
        }
        boolean stop = stopRequested.getAsBoolean();
        if (stop || waiting.size() >= FLUSH_ROWS || before - lastFlushNanos >= FLUSH_NANOS) {
            tryFlush();
        }
        lastSaveNanos = System.nanoTime();
        saveNanos += lastSaveNanos - before;
        return stop;
    }

    boolean isTimeUp() {
        return timeUp;
    }

    void complete(SolverState state) {
        long before = System.nanoTime();
        StoredCheckpoint end = at(before, state);
        flushUntilWritten();
        untilWritten(() -> {
            long saveMs = TimeUnit.NANOSECONDS.toMillis(savedNanosBefore + saveNanos + System.nanoTime() - before);
            store.completeSquare(key, new StoredCheckpoint(end.state(), end.solveMs(), saveMs));
        });
    }

    private void flushUntilWritten() {
        untilWritten(() -> {
            store.saveCheckpoints(key, waiting);
            waiting.clear();
        });
    }

    /** DB'ye ulasilamazsa saatlerce suren kare bosa gitmesin diye basarana kadar dener. */
    private void untilWritten(Runnable write) {
        while (true) {
            try {
                write.run();
                return;
            } catch (RuntimeException e) {
                System.err.println("[batch] kare sonucu yazilamadi, 30 sn sonra tekrar denenecek: " + e.getMessage());
                if (stopRequested.getAsBoolean()) {
                    throw e;
                }
                sleep();
            }
        }
    }

    /** Bu oturumda sadece cozmeye giden sure. */
    private long solvedNanos(long now) {
        return now - startNanos - saveNanos;
    }

    private StoredCheckpoint at(long nanos, SolverState state) {
        long solveNanos = previousSolveNanos + solvedNanos(nanos);
        return new StoredCheckpoint(state, TimeUnit.NANOSECONDS.toMillis(solveNanos),
                TimeUnit.NANOSECONDS.toMillis(savedNanosBefore + saveNanos));
    }

    /** Yazilamazsa satirlar bekler, sonraki checkpoint'te tekrar denenir; cozucu durmaz. */
    private void tryFlush() {
        try {
            store.saveCheckpoints(key, waiting);
            waiting.clear();
        } catch (RuntimeException e) {
            System.err.println("[batch] checkpoint yazilamadi, sonra tekrar denenecek: " + e.getMessage());
        }
        lastFlushNanos = System.nanoTime();
    }

    private static void sleep() {
        try {
            Thread.sleep(RETRY_MS);
        } catch (InterruptedException e) {
            throw new IllegalStateException("beklerken kesildi", e);
        }
    }
}
