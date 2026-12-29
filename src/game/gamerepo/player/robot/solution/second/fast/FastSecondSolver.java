package game.gamerepo.player.robot.solution.second.fast;

import game.RunMapType;
import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;

/**
 * 2. cozumun hizli hali: ayni cikmaz sokak kurali, ama tahta tek bir {@code long}
 * (bitboard) ve cozme sirasinda hic nesne uretilmiyor. Kural icin gereken her sey o anki
 * tahtadan hesaplanir; onceki adimlardan bilgi saklanmaz, bu yuzden geri alirken
 * temizlenecek bir hafiza da yoktur.
 *
 * <p>Kural: w = bos bir karenin bos komsu sayisi.
 * <ul>
 *   <li>w = 0 ve son kare degil: o kareye girilse cikilamaz, girilmese bir daha ulasilamaz -> cikmaz.</li>
 *   <li>w = 1 ve su anki kareye komsu DEGIL: yolun bitis karesi olmak zorunda; en fazla 1 tane olabilir.</li>
 *   <li>w = 1 ve su anki kareye komsu: ya simdi girilir ya da bitis karesi olur.</li>
 *   <li>w = 1 olanlar toplam 2'den fazlaysa cikmaz; tam 2 ise komsu olanlardan birine girmek zorunlu.</li>
 * </ul>
 */
public final class FastSecondSolver extends BitboardSolver {

    public FastSecondSolver(int rows, int cols, RunMapType requested) {
        super(rows, cols, requested);
    }

    @Override
    protected void solveFrom(int start, long free, int left) {
        visit(start, free, left);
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
            if (enterBranch(square, left)) {
                visit(square, free & ~(1L << square), left - 1);
                leaveBranch(left);
            }
        }
    }
}
