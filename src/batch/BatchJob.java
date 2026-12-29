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

    /**
     * Bir algoritma butun tahtalarini bitirmeden sonrakine gecilmez. Her tahtada tarama tipleri art arda
     * kosar: UNIQUE'te biten kareler ALL'da yeniden cozulmez.
     */
    static List<BatchJob> plan(List<BatchAlgorithm> algorithms, List<Integer> sizes, List<RunMapType> types) {
        List<BatchJob> jobs = new ArrayList<>();
        for (BatchAlgorithm algorithm : algorithms) {
            for (int size : sizes) {
                for (RunMapType type : types) {
                    jobs.add(new BatchJob(algorithm, size, type));
                }
            }
        }
        return jobs;
    }

    @Override
    public String toString() {
        return size + "x" + size + " " + runMapType + ", algoritma " + algorithm.key();
    }
}
