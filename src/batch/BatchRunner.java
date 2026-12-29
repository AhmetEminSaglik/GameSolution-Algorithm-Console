package batch;

import game.play.checkpoint.SquareRun;

import java.util.List;

/** Isleri tek thread'de, sirayla cozer; her baslangic karesi ve her is bitince DB'ye yazar. */
final class BatchRunner {

    private enum Outcome { DONE, STOPPED, TIME_UP }

    private final BatchStore store;
    private volatile boolean stopRequested;
    private volatile boolean done;

    BatchRunner(BatchStore store) {
        this.store = store;
    }

    void requestStop() {
        stopRequested = true;
    }

    boolean isDone() {
        return done;
    }

    void run(List<BatchJob> jobs) {
        try {
            store.savePlan(jobs);
            ResultTables.writeFiles(store.results());
            for (BatchJob job : jobs) {
                if (!runJob(job)) {
                    System.out.println("[batch] durduruldu, ayni komutla kaldigi yerden devam eder.");
                    return;
                }
            }
            System.out.println("[batch] butun isler bitti.");
        } finally {
            done = true;
        }
    }

    /** @return false = durdurma istendi. */
    private boolean runJob(BatchJob job) {
        if (store.hasResult(job)) {
            System.out.println("[batch] " + job + ": daha once bitmis, atlandi.");
            return !stopRequested;
        }
        System.out.println("[batch] " + job + ": basliyor");
        for (BatchJob.StartSquare square : job.squares()) {
            if (stopRequested) {
                return false;
            }
            Outcome outcome = solveSquare(job, square);
            if (outcome == Outcome.STOPPED) {
                return false;
            }
            if (outcome == Outcome.TIME_UP) {
                store.pause(job);
                System.out.println("[batch] " + job + ": SURESI DOLDU (" + BatchResult.durationText(job.limitMs())
                        + "), siradakine geciliyor. " + store.progressText(job));
                return true;
            }
        }
        BatchResult result = store.saveResult(job);
        System.out.println("[batch] " + job + ": BITTI, " + result.solveText() + ", " + result.totalSolutions() + " cozum");
        ResultTables.writeFiles(store.results());
        return true;
    }

    private Outcome solveSquare(BatchJob job, BatchJob.StartSquare square) {
        SquareKey key = store.key(job, square);
        if (store.isCompleted(key)) {
            return Outcome.DONE;       // orn. UNIQUE'te bitmis
        }
        long timeLeftMs = job.isLimited() ? job.limitMs() - store.solveMs(job) : BatchJob.NO_LIMIT;
        if (timeLeftMs <= 0) {
            return Outcome.TIME_UP;
        }
        store.unpause(job);
        StoredCheckpoint from = store.openSquare(key);
        CheckpointKeeper keeper = new CheckpointKeeper(store, key, from, job.solutionInterval(), timeLeftMs, () -> stopRequested);
        SquareRun run = job.algorithm().solve(job.size(), square.x(), square.y(), from.state(),
                job.solutionInterval() == 1, keeper);
        if (!run.finished()) {
            return keeper.isTimeUp() ? Outcome.TIME_UP : Outcome.STOPPED;
        }
        keeper.complete(run.state());
        System.out.println("[batch] " + job + " (" + square.x() + "," + square.y() + ") = " + run.state().solutions());
        return Outcome.DONE;
    }
}
