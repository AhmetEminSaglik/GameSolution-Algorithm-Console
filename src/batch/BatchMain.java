package batch;

import persistence.DbConfig;

import java.util.Arrays;

/** Soru sormadan sirayla kosar. Ayni komut tekrar calistirilinca bitenleri atlar, yarim kalana devam eder. */
public final class BatchMain {

    private static final long SHUTDOWN_WAIT_MS = 60_000;

    private BatchMain() {
    }

    public static boolean isRequested(String[] args) {
        return Arrays.stream(args).anyMatch("--batch"::equals);
    }

    /** @return process cikis kodu; 0 = hepsi bitti ya da istek uzerine durdu. */
    public static int run(String[] args) {
        BatchOptions options;
        try {
            options = BatchOptions.parse(args);
        } catch (IllegalArgumentException e) {
            System.err.println("[batch] " + e.getMessage());
            return 2;
        }
        try (BatchStore store = new BatchStore(DbConfig.load())) {
            BatchRunner runner = new BatchRunner(store);
            Thread solving = Thread.currentThread();
            Thread hook = new Thread(() -> stopAndWait(runner, solving), "batch-stop");
            Runtime.getRuntime().addShutdownHook(hook);
            runner.run(BatchJob.plan(options.algorithms(), options.sizes(), options.types()));
        } catch (Exception e) {
            System.err.println("[batch] durdu: " + e.getMessage());
            return 1;
        }
        if (options.keepAlive()) {
            waitForShutdown();
        }
        return 0;
    }

    private static void waitForShutdown() {
        try {
            Thread.sleep(Long.MAX_VALUE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Ctrl+C ya da systemctl stop: son checkpoint yazilana kadar process'i ayakta tutar. */
    private static void stopAndWait(BatchRunner runner, Thread solving) {
        if (runner.isDone()) {
            return;
        }
        runner.requestStop();
        long deadline = System.currentTimeMillis() + SHUTDOWN_WAIT_MS;
        while (!runner.isDone() && solving.isAlive() && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}
