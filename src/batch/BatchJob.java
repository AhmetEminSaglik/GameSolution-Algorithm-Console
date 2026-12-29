package batch;

import game.RunMapType;

import java.util.ArrayList;
import java.util.List;

/** Siradaki bir is: bir algoritma, bir kare tahta, UNIQUE ya da ALL. */
record BatchJob(BatchAlgorithm algorithm, int size, RunMapType runMapType) {

    record StartSquare(int x, int y, int multiplier) {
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

    /** 5x5'te her cozum, 6x6'da 100 binde bir, daha buyukte 1 milyonda bir checkpoint. */
    long solutionInterval() {
        return size <= 5 ? 1 : size == 6 ? 100_000 : 1_000_000;
    }

    /** 1. algoritma 7x7 ve ustunde aylar surer; digerlerini bekletmesin. */
    private boolean endless() {
        return algorithm == BatchAlgorithm.FIRST && size >= 7;
    }

    /** Once butun UNIQUE'ler, sonra ALL'lar; {@link #endless} olanlar en sonda. */
    static List<BatchJob> plan(List<BatchAlgorithm> algorithms, List<Integer> sizes, List<RunMapType> types) {
        List<BatchJob> jobs = new ArrayList<>();
        List<BatchJob> last = new ArrayList<>();
        for (RunMapType type : types) {
            for (int size : sizes) {
                for (BatchAlgorithm algorithm : algorithms) {
                    BatchJob job = new BatchJob(algorithm, size, type);
                    (job.endless() ? last : jobs).add(job);
                }
            }
        }
        jobs.addAll(last);
        return jobs;
    }

    @Override
    public String toString() {
        return size + "x" + size + " " + runMapType + ", algoritma " + algorithm.key();
    }
}
