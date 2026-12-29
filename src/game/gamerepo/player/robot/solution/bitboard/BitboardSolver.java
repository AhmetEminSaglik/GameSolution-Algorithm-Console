package game.gamerepo.player.robot.solution.bitboard;

import game.RunMapType;
import game.location.Direction;
import game.play.ProgressLogger;
import game.play.checkpoint.SolverState;
import game.play.checkpoint.SquareRun;
import game.play.checkpoint.SquareWatcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Tahtayi tek bir {@code long}'da tutan cozuculerin ortak govdesi: baslangic karelerini gezer,
 * sayaclari ve sonucu toplar. Hangi yola devam edilecegine alt sinif karar verir.
 *
 * <p>Yollari tek tek gezer ama saklamaz. En fazla 64 kare (8x8).
 */
public abstract class BitboardSolver {

    public static final int MAX_SQUARES = Long.SIZE;
    /** Bu cozuculer saniyede yuz binlerce cozum bulur; 100 binde bir basmak konsolu doldurur. */
    private static final long PROGRESS_INTERVAL = 10_000_000;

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
    /** {@code neighbours[kare]}: o kareden gidilebilen kareler. */
    protected final long[] neighbours;

    protected long solutions;
    protected long forwardSteps;
    protected long backSteps;
    protected long deadEnds;
    private String currentStart = "?";
    protected ProgressLogger progress;

    /** Bu kadardan cok bos kare varken girilen dallarin sonunda durulabilir; altindakiler bolunmeden cozulur. */
    private int branchLeft = Integer.MAX_VALUE;    // checkpoint kapali
    private SquareWatcher watcher;
    private final byte[] path;
    /** Devam edilen checkpoint'in yolu; oraya varilinca null olur. */
    private byte[] resumePath;
    /** Son kaydedilen durum; durdurulunca sonuc budur. */
    private SolverState lastState;

    /** Durdurma istegi: ozyinelemeden tek seferde cikmak icin. */
    private static final class Stopped extends RuntimeException {
        Stopped() {
            super(null, null, false, false);
        }
    }

    protected BitboardSolver(int rows, int cols, RunMapType requested) {
        this(rows, cols, requested, MAX_SQUARES);
    }

    /** {@code maxSquares} 64'u asarsa {@link #neighbours} kurulmaz; alt sinif kendi tahtasini tutar. */
    protected BitboardSolver(int rows, int cols, RunMapType requested, int maxSquares) {
        if (rows <= 0 || cols <= 0 || (long) rows * cols > maxSquares) {
            throw new IllegalArgumentException("En fazla " + maxSquares + " kare destekleniyor: " + rows + "x" + cols);
        }
        this.rows = rows;
        this.cols = cols;
        this.squareCount = rows * cols;
        this.runMapType = requested.validFor(rows, cols);
        this.neighbours = supports(rows, cols) ? buildNeighbours() : null;
        this.path = new byte[squareCount];
    }

    public static boolean supports(int rows, int cols) {
        return rows > 0 && cols > 0 && (long) rows * cols <= MAX_SQUARES;
    }

    public RunMapType runMapType() {
        return runMapType;
    }

    public Result solve() {
        return solve(square -> { });
    }

    /** {@code onSquareDone}: her baslangic karesi bitince cagrilir (uzun kosuda sonuc hemen yazilabilsin). */
    public Result solve(Consumer<SquareResult> onSquareDone) {
        solutions = 0;
        forwardSteps = 0;
        backSteps = 0;
        deadEnds = 0;
        progress = new ProgressLogger(PROGRESS_INTERVAL, 0,
                () -> forwardSteps + backSteps, () -> backSteps, () -> deadEnds, () -> currentStart);

        long startNanos = System.nanoTime();
        long wholeBoardTotal = 0;
        List<SquareResult> squares = new ArrayList<>();
        for (int y = 0; y < cols; y++) {      // StartSquares ile ayni sira: once x ilerler
            for (int x = 0; x < rows; x++) {
                int multiplier = runMapType.multiplier(rows, x, y);
                if (multiplier == 0) {
                    continue;
                }
                currentStart = "(" + x + "," + y + ")";
                int start = x * cols + y;
                long before = solutions;
                solveFrom(start, allSquares() & ~(1L << start), squareCount - 1);
                long found = solutions - before;
                wholeBoardTotal += found * multiplier;
                SquareResult square = new SquareResult(x, y, found, multiplier);
                squares.add(square);
                onSquareDone.accept(square);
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

    private long allSquares() {
        return squareCount == Long.SIZE ? -1L : (1L << squareCount) - 1;
    }

    /**
     * Tek bir baslangic karesini, checkpoint alarak cozer.
     *
     * <p>Kaydedilen yolun anlami: "bu yolun devamindaki ve sirada ondan onceki her dal bitti". Dallarin
     * sirasi tahtadan belli oldugu icin denenmis yonleri ayrica saklamaya gerek yok.
     *
     * @param from       devam edilecek yer; null ise karenin basindan
     * @param branchLeft bundan cok bos kare varken girilen her dalin sonunda {@code watcher}'a sorulur
     */
    public SquareRun solveSquare(int x, int y, SolverState from, int branchLeft, SquareWatcher watcher) {
        int start = x * cols + y;
        this.branchLeft = branchLeft;
        this.watcher = watcher;
        path[0] = (byte) start;
        resumePath = from == null ? null : from.path();
        solutions = from == null ? 0 : from.solutions();
        // Kareye giris adim sayilmaz ama visit() onu sayar; devamda ayni giris ikinci kez sayilacak.
        backSteps = from == null ? 0 : from.backSteps();
        forwardSteps = from == null ? 0 : from.steps() - from.backSteps();
        deadEnds = from == null ? 0 : from.dummyBackSteps();
        currentStart = "(" + x + "," + y + ")";
        progress = new ProgressLogger(PROGRESS_INTERVAL, solutions,
                () -> forwardSteps + backSteps, () -> backSteps, () -> deadEnds, () -> currentStart);
        try {
            solveFrom(start, allSquares() & ~(1L << start), squareCount - 1);
        } catch (Stopped stop) {
            return new SquareRun(false, lastState);
        }
        if (resumePath != null) {
            throw new IllegalStateException("Checkpoint'teki yol bu cozucuyle bulunamadi");
        }
        backSteps--;             // kareden cikis da adim degil
        return new SquareRun(true, state(1));
    }

    private SolverState state(int pathLength) {
        return SolverState.ofPath(Arrays.copyOf(path, pathLength), solutions,
                forwardSteps - 1 + backSteps, backSteps, deadEnds);
    }

    /**
     * {@code left} bos kare varken {@code square}'e girilmeden once cagrilir. false: checkpoint'ten
     * once bitmis dal, atla. Kisa dallarda tek bir karsilastirmadir.
     */
    protected final boolean enterBranch(int square, int left) {
        return left <= branchLeft || enterLongBranch(square, left);
    }

    /** Checkpoint'teki yere henuz varilmadi: gecilen dallarin bir kismi atlaniyor. */
    protected final boolean isResuming() {
        return resumePath != null;
    }

    /** {@link #enterBranch} true dondurduyse, o daldan donunce cagrilir. */
    protected final void leaveBranch(int left) {
        if (left > branchLeft && watcher.isDue(solutions)) {
            int pathLength = squareCount - left + 1;
            if (watcher.save(() -> state(pathLength))) {
                lastState = state(pathLength);
                throw new Stopped();
            }
        }
    }

    private boolean enterLongBranch(int square, int left) {
        int depth = squareCount - left;
        path[depth] = (byte) square;
        if (resumePath == null) {
            return true;
        }
        if (resumePath[depth] != square) {
            return false;
        }
        if (depth == resumePath.length - 1) {
            resumePath = null;
            return false;
        }
        forwardSteps--;          // yarim kalan dal: girisi checkpoint saymisti
        return true;
    }

    /**
     * {@code start}'tan baslayip butun bos kareleri gezen yollari bulur; sayaclari gunceller.
     * {@code free}: bos kareler, {@code left}: kac tane oldugu.
     */
    protected abstract void solveFrom(int start, long free, int left);

    private long[] buildNeighbours() {
        long[] result = new long[squareCount];
        for (int x = 0; x < rows; x++) {
            for (int y = 0; y < cols; y++) {
                for (Direction direction : Direction.FORWARD) {
                    int nx = x + direction.dx;
                    int ny = y + direction.dy;
                    if (nx >= 0 && ny >= 0 && nx < rows && ny < cols) {
                        result[x * cols + y] |= 1L << (nx * cols + ny);
                    }
                }
            }
        }
        return result;
    }
}
