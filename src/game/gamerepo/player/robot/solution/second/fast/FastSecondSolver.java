package game.gamerepo.player.robot.solution.second.fast;

import game.play.ProgressLogger;
import persistence.RunMapType;

import java.util.ArrayList;
import java.util.List;

/**
 * 2. cozumun hizli hali: ayni cikmaz sokak kurali, ama tahta tek bir {@code long}
 * (bitboard) ve cozme sirasinda hic nesne uretilmiyor. Kural icin gereken her sey o anki
 * tahtadan hesaplanir; onceki adimlardan bilgi saklanmaz, bu yuzden geri alirken
 * temizlenecek bir hafiza da yoktur.
 *
 * <p>Sadece SAYAR: yollari tutmaz, DB'ye yazmaz. En fazla 64 kare (8x8).
 *
 * <p>Kural: w = bos bir karenin bos komsu sayisi.
 * <ul>
 *   <li>w = 0 ve son kare degil: o kareye girilse cikilamaz, girilmese bir daha ulasilamaz -> cikmaz.</li>
 *   <li>w = 1 ve su anki kareye komsu DEGIL: yolun bitis karesi olmak zorunda; en fazla 1 tane olabilir.</li>
 *   <li>w = 1 ve su anki kareye komsu: ya simdi girilir ya da bitis karesi olur.</li>
 *   <li>w = 1 olanlar toplam 2'den fazlaysa cikmaz; tam 2 ise komsu olanlardan birine girmek zorunlu.</li>
 * </ul>
 */
public final class FastSecondSolver {

    public static final int MAX_SQUARES = Long.SIZE;
    /** Bu cozucu saniyede yuz binlerce cozum bulur; 100 binde bir basmak konsolu doldurur. */
    private static final long PROGRESS_INTERVAL = 10_000_000;

    private static final int[][] MOVES = {
            {0, 3}, {2, 2}, {3, 0}, {2, -2}, {0, -3}, {-2, -2}, {-3, 0}, {-2, 2}
    };

    /** {@code multiplier}: bu karenin simetriyle temsil ettigi baslangic karesi sayisi (ALL'da hep 1). */
    public record SquareResult(int x, int y, long solutions, int multiplier) {
    }

    /**
     * {@code totalStep} ve {@code totalBackStep} PlayGame'in sayaclariyla ayni sekilde sayilir.
     * {@code deadEnds}: cozum olmadan, hic ilerleyemeden geri donulen kare sayisi.
     */
    public record Result(RunMapType runMapType, List<SquareResult> squares, long totalSolved, long wholeBoardTotal,
                         long totalStep, long totalBackStep, long deadEnds, long elapsedNanos) {
    }

    private final int rows;
    private final int cols;
    private final int squareCount;
    private final RunMapType runMapType;
    private final long[] neighbours;

    private long solutions;
    private long forwardSteps;
    private long backSteps;
    private long deadEnds;
    private String currentStart = "?";
    private ProgressLogger progress;

    public FastSecondSolver(int rows, int cols, RunMapType requested) {
        if (!supports(rows, cols)) {
            throw new IllegalArgumentException("En fazla " + MAX_SQUARES + " kare destekleniyor: " + rows + "x" + cols);
        }
        this.rows = rows;
        this.cols = cols;
        this.squareCount = rows * cols;
        // UNIQUE'in carpanlari kare tahtanin 8 simetrisine dayanir; dikdortgende gecersiz.
        this.runMapType = rows == cols ? requested : RunMapType.ALL;
        this.neighbours = buildNeighbours();
    }

    public static boolean supports(int rows, int cols) {
        return rows > 0 && cols > 0 && (long) rows * cols <= MAX_SQUARES;
    }

    public RunMapType runMapType() {
        return runMapType;
    }

    public Result solve() {
        solutions = 0;
        forwardSteps = 0;
        backSteps = 0;
        deadEnds = 0;
        progress = new ProgressLogger(PROGRESS_INTERVAL, 0,
                () -> forwardSteps + backSteps, () -> backSteps, () -> currentStart);

        long startNanos = System.nanoTime();
        long allSquares = squareCount == Long.SIZE ? -1L : (1L << squareCount) - 1;
        long wholeBoardTotal = 0;
        List<SquareResult> squares = new ArrayList<>();
        for (int x = 0; x < rows; x++) {
            for (int y = 0; y < cols; y++) {
                int multiplier = multiplier(x, y);
                if (multiplier == 0) {
                    continue;
                }
                currentStart = "(" + x + "," + y + ")";
                int start = x * cols + y;
                long before = solutions;
                visit(start, allSquares & ~(1L << start), squareCount - 1);
                long found = solutions - before;
                wholeBoardTotal += found * multiplier;
                squares.add(new SquareResult(x, y, found, multiplier));
            }
        }
        // PlayGame ile ayni sayim: baslangic karesine konma/kaldirma adim degildir,
        // bir baslangic karesinden digerine gecis 1 adimdir.
        int starts = squares.size();
        long totalBackStep = backSteps - starts;
        long totalStep = (forwardSteps - starts) + totalBackStep + starts - 1;
        return new Result(runMapType, List.copyOf(squares), solutions, wholeBoardTotal,
                totalStep, totalBackStep, deadEnds, System.nanoTime() - startNanos);
    }

    /** Kareye gir, devamini cozdur, geri al. {@code free}: bos kareler, {@code left}: kac tane kaldigi. */
    private void visit(int square, long free, int left) {
        forwardSteps++;
        progress.onRound(forwardSteps, solutions);
        if (left == 0) {
            solutions++;
            progress.onSolution(solutions);
        } else {
            moveOn(neighbours[square] & free, free, left);
        }
        backSteps++;
    }

    private void moveOn(long candidates, long free, int left) {
        if (left == 1) {
            if (candidates == 0) {
                deadEnds++;
            } else {
                visit(Long.numberOfTrailingZeros(candidates), 0, 0);
            }
            return;
        }

        int endSquares = 0;        // w = 1, komsu degil: bitis karesi olmak zorunda
        int oneWayCount = 0;       // w = 1, komsu
        long oneWaySquares = 0;
        for (long rest = free; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            int ways = Long.bitCount(neighbours[square] & free);
            if (ways > 1) {
                continue;
            }
            if (ways == 0) {
                deadEnds++;
                return;
            }
            if ((candidates >>> square & 1) != 0) {
                oneWayCount++;
                oneWaySquares |= 1L << square;
            } else {
                endSquares++;
            }
            if (endSquares > 1 || endSquares + oneWayCount > 2) {
                deadEnds++;
                return;
            }
        }
        if (candidates == 0) {
            deadEnds++;
            return;
        }

        visitAll(oneWaySquares, free, left);
        if (endSquares + oneWayCount < 2) {
            visitAll(candidates & ~oneWaySquares, free, left);
        }
    }

    private void visitAll(long squares, long free, int left) {
        for (long rest = squares; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            visit(square, free & ~(1L << square), left - 1);
        }
    }

    /** 0 = bu kareden baslama (UNIQUE'te temel bolgenin disi: 0 <= y <= x <= half). */
    private int multiplier(int x, int y) {
        if (runMapType == RunMapType.ALL) {
            return 1;
        }
        int half = (rows - 1) / 2;
        if (y > x || x > half) {
            return 0;
        }
        boolean onMiddleLine = rows % 2 == 1 && x == half;
        if (onMiddleLine && y == half) {
            return 1;
        }
        return x == y || onMiddleLine ? 4 : 8;
    }

    private long[] buildNeighbours() {
        long[] result = new long[squareCount];
        for (int x = 0; x < rows; x++) {
            for (int y = 0; y < cols; y++) {
                for (int[] move : MOVES) {
                    int nx = x + move[0];
                    int ny = y + move[1];
                    if (nx >= 0 && ny >= 0 && nx < rows && ny < cols) {
                        result[x * cols + y] |= 1L << (nx * cols + ny);
                    }
                }
            }
        }
        return result;
    }
}
