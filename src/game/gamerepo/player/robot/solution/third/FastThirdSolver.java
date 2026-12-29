package game.gamerepo.player.robot.solution.third;

import game.RunMapType;
import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;

/**
 * 3. cozumun hizli hali (3h). {@link ThirdSolver} kurallarina iki sey ekler; cozumlerin hepsini yine
 * tek tek gezer, sadece cozume cikmayan dallara daha az girer:
 * <ul>
 *   <li><b>Iki komsulu kare:</b> iki bos komsusu kalan kareye (su anki kareye komsu degilse) yol birinden
 *       girip otekinden cikmak zorunda. Bir karenin boyle en fazla 2 komsusu olabilir. Tek istisna yolun
 *       bittigi karedir; yeri henuz belli degilse sinir 3 olur.</li>
 *   <li><b>Cozumsuz durum hafizasi:</b> ayni bos kareler ve ayni konum daha once cozumsuz ciktiysa bir daha
 *       girilmez. Cozumlu durumlar saklanmaz. Tablo sabit boyutludur, yeni kayit eskisinin ustune yazar.</li>
 * </ul>
 * Bir kareye girilince sadece onun komsulari degistigi icin kurala da sadece orada bakilir.
 */
public final class FastThirdSolver extends BitboardSolver {

    /** Bundan az bos kare varken dal kisadir; tabloya bakmak dali gezmekten pahali. */
    private static final int MEMORY_MIN_LEFT = 14;
    /** Bundan az adim suren cozumsuz dal saklanmaz, uzun dallarin yerini almasin. */
    private static final int MEMORY_MIN_STEPS = 8;
    private static final int TWO_WAY_MIN_LEFT = 10;

    /** Art arda (bos kareler, bulunulan kare + 1). */
    private final long[] unsolvable;
    private final int hashShift;

    public FastThirdSolver(int rows, int cols, RunMapType requested) {
        super(rows, cols, requested);
        // Tablo islemci onbellegine sigmali; buyuk tablo daha cok dal keser ama daha yavas calisir.
        int bits = rows * cols > 36 ? 19 : 16;
        this.unsolvable = new long[2 << bits];
        this.hashShift = Long.SIZE - bits;
    }

    @Override
    protected void solveFrom(int start, long free, int left) {
        long oneWay = 0;
        long twoWay = 0;
        for (long rest = free; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            int ways = Long.bitCount(neighbours[square] & free);
            if (ways == 1) {
                oneWay |= 1L << square;
            } else if (ways == 2) {
                twoWay |= 1L << square;
            }
        }
        visit(start, free, oneWay, twoWay, 0, left);
    }

    /** {@code oneWay}, {@code twoWay}: girmeden onceki tek ve iki komsulu kareler; {@code previous}: onceki adaylar. */
    private void visit(int square, long free, long oneWay, long twoWay, long previous, int left) {
        forwardSteps++;
        progress.onRound(forwardSteps, solutions);
        if (left == 0) {
            solutions++;
            progress.onSolution(solutions);
        } else if (left >= MEMORY_MIN_LEFT && !isResuming()) {
            moveOnUnlessUnsolvable(square, free, oneWay & free, twoWay & free, previous, left);
        } else {
            moveOn(neighbours[square] & free, free, oneWay & free, twoWay & free, previous, left);
        }
        backSteps++;
    }

    /** Checkpoint'e donulurken cagrilmaz: atlanan kisimda cozum olabilir, dal cozumsuz sanilirdi. */
    private void moveOnUnlessUnsolvable(int square, long free, long oneWay, long twoWay, long previous, int left) {
        int slot = 2 * (int) (((free ^ (long) square << 57) * 0x9E3779B97F4A7C15L) >>> hashShift);
        if (unsolvable[slot] == free && unsolvable[slot + 1] == square + 1) {
            deadEnds++;
            return;
        }
        long solutionsBefore = solutions;
        long stepsBefore = forwardSteps;
        moveOn(neighbours[square] & free, free, oneWay, twoWay, previous, left);
        if (solutions == solutionsBefore && forwardSteps - stepsBefore >= MEMORY_MIN_STEPS) {
            unsolvable[slot] = free;
            unsolvable[slot + 1] = square + 1;
        }
    }

    private void moveOn(long candidates, long free, long oneWay, long twoWay, long previous, int left) {
        if (candidates == 0) {
            deadEnds++;
            return;
        }
        if (left == 1) {
            visit(Long.numberOfTrailingZeros(candidates), 0, 0, 0, 0, 0);
            return;
        }
        long end = oneWay & ~candidates;
        if (!isSingle(end)) {
            deadEnds++;
            return;
        }
        // Kenarlari zorunlu kareler; komsulari arasinda bunlardan en fazla `limit` tane olabilir.
        long forced = left >= TWO_WAY_MIN_LEFT ? twoWay & ~candidates | end : 0;
        int limit = end != 0 ? 2 : 3;
        for (long rest = forced & previous; rest != 0; rest &= rest - 1) {
            long ways = neighbours[Long.numberOfTrailingZeros(rest)] & free;
            for (; ways != 0; ways &= ways - 1) {
                if (Long.bitCount(neighbours[Long.numberOfTrailingZeros(ways)] & forced) > limit) {
                    deadEnds++;
                    return;
                }
            }
        }
        long next = candidates;
        // Girilen kare artik dolu: komsularinin bos komsu sayisi 1 azaldi.
        for (long rest = candidates; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            long bit = 1L << square;
            long ways = neighbours[square] & free;
            if (ways == 0) {
                deadEnds++;
                return;
            }
            long others = ways & (ways - 1);
            if (others == 0) {
                oneWay |= bit;
                twoWay &= ~bit;
            } else if (isSingle(others)) {
                twoWay |= bit;
            }
            // Buraya girilirse bir kenari bizimle dolar, zorunlu komsularinin hepsine yer kalmaz.
            if (Long.bitCount(neighbours[square] & forced) >= limit) {
                next &= ~bit;
            }
        }
        next = keepRequired(next, oneWay & candidates, end);
        if (next == 0) {
            deadEnds++;
            return;
        }
        for (long rest = next; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            if (enterBranch(square, left)) {
                visit(square, free & ~(1L << square), oneWay, twoWay, candidates, left - 1);
                leaveBranch(left);
            }
        }
    }

    /** Tek komsulu aday ya simdi girilecek ya da bitis olacak karedir; ikisine de yer kalmadiysa 0. */
    private static long keepRequired(long next, long oneWayCandidates, long end) {
        if (oneWayCandidates == 0) {
            return next;
        }
        if (isSingle(oneWayCandidates)) {
            return end == 0 ? next : next & oneWayCandidates;
        }
        boolean two = isSingle(oneWayCandidates & (oneWayCandidates - 1));
        return end == 0 && two ? next & oneWayCandidates : 0;
    }

    /** Bos kume de tek sayilir. */
    private static boolean isSingle(long squares) {
        return (squares & (squares - 1)) == 0;
    }
}
