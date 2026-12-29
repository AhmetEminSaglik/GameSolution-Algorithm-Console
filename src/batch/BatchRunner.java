package batch;

import game.play.checkpoint.SquareRun;

import java.util.List;
import java.util.Optional;

/** Isleri tek thread'de, sirayla cozer; her baslangic karesi ve her is bitince DB'ye yazar. */
final class BatchRunner {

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
            if (stopRequested || !solveSquare(job, square)) {
                return false;
            }
        }
        BatchResult result = store.saveResult(job);
        System.out.println("[batch] " + job + ": BITTI, " + result.solveText() + ", " + result.totalSolutions() + " cozum");
        ResultTables.writeFiles(store.results());
        return true;
    }

    private boolean solveSquare(BatchJob job, BatchJob.StartSquare square) {
        SquareKey key = store.key(job, square);
        Optional<StoredCheckpoint> last = store.openSquare(key);
        if (last.isEmpty()) {
            return true;       // kare zaten bitmis (orn. UNIQUE'te)
        }
        StoredCheckpoint from = last.get();
        CheckpointKeeper keeper = new CheckpointKeeper(store, key, from, job.solutionInterval(), () -> stopRequested);
        SquareRun run = job.algorithm().solve(job.size(), square.x(), square.y(), from.state(),
                job.solutionInterval() == 1, keeper);
        if (!run.finished()) {
            return false;
        }
        keeper.complete(run.state());
        System.out.println("[batch] " + job + " (" + square.x() + "," + square.y() + ") = " + run.state().solutions());
        return true;
    }
}
