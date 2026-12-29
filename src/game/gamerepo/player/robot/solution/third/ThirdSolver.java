package game.gamerepo.player.robot.solution.third;

import game.RunMapType;
import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;

/**
 * 3. cozum: komsu sayisi. Her bos karenin kac bos komsusu kaldigi izlenir; adim atilinca sadece
 * o karenin komsulari degisir, bu yuzden her adimda tum tahtaya degil en fazla 8 kareye bakilir.
 *
 * <p>Temel kural ("tek komsulu" = tek bos komsusu kalan bos kare):
 * <ul>
 *   <li>Bos komsusu kalmayan kare varsa ve o son kare degilse geri don.</li>
 *   <li>Su anki kareye komsu olmayan tek komsulu kare bitis karesidir; en fazla 1 tane olabilir.</li>
 *   <li>Tek komsulu kareler toplam 2'den fazlaysa geri don; tam 2 ise komsu olan birine girmek zorunlu.</li>
 * </ul>
 *
 * <p>{@code groupRules} acikken ayrica:
 * <ul>
 *   <li><b>Grup:</b> bos kareler tek grup olmali; ayrildilarsa geri don.</li>
 *   <li><b>Mavi kare:</b> bulunulan gruptan disari acilan tek kapi. Once bu gruptaki kareler biter, sonra
 *       maviden gecilir. Bulunulan gruptan birden fazla mavi cikiyorsa geri don: birinden gecilince
 *       otekinin arkasi hic doldurulamaz. Mavinin arkasindaki grubun da kendi mavisi olabilir; o, siraya
 *       girer ve sorun degildir.</li>
 * </ul>
 * Mavinin bu tarafta bos komsusu bitince hemen girilmesi ayrica yazilmaz: girilmezse mavi bu taraftan
 * kopar ve grup kurali o dali zaten keser.
 */
public final class ThirdSolver extends BitboardSolver {

    private final boolean groupRules;
    /** Mavi karelerin ayirdigi iki parca, art arda. Sadece {@link #keepBlueOrder} icinde kullanilir. */
    private final long[] parts = new long[2 * MAX_SQUARES];

    public ThirdSolver(int rows, int cols, RunMapType requested, boolean groupRules) {
        super(rows, cols, requested);
        this.groupRules = groupRules;
    }

    @Override
    protected void solveFrom(int start, long free, int left) {
        long oneWay = 0;
        for (long rest = free; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            if (Long.bitCount(neighbours[square] & free) == 1) {
                oneWay |= 1L << square;
            }
        }
        visit(start, free, oneWay, left);
    }

    /** Kareye gir, devamini cozdur, geri al. {@code oneWay}: girmeden onceki tek komsulu kareler. */
    private void visit(int square, long free, long oneWay, int left) {
        forwardSteps++;
        progress.onRound(forwardSteps, solutions);
        if (left == 0) {
            solutions++;
            progress.onSolution(solutions);
        } else {
            moveOn(neighbours[square] & free, free, oneWay & free, left);
        }
        backSteps++;
    }

    private void moveOn(long candidates, long free, long oneWay, int left) {
        if (candidates == 0) {
            deadEnds++;
            return;
        }
        if (left == 1) {
            visit(Long.numberOfTrailingZeros(candidates), 0, 0, 0);
            return;
        }
        // Girilen kare artik dolu: komsularinin bos komsu sayisi 1 azaldi.
        for (long rest = candidates; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            long ways = neighbours[square] & free;
            if (ways == 0) {
                deadEnds++;
                return;
            }
            if (isSingle(ways)) {
                oneWay |= 1L << square;
            }
        }
        long end = oneWay & ~candidates;
        int oneWayCount = Long.bitCount(oneWay);
        if (oneWayCount > 2 || !(end == 0 || isSingle(end))) {
            deadEnds++;
            return;
        }
        long next = oneWayCount == 2 ? oneWay & candidates : candidates;
        if (groupRules) {
            next = isOneGroup(candidates, free) ? keepBlueOrder(next, free, end) : 0;
            if (next == 0) {
                deadEnds++;
                return;
            }
        }
        for (long rest = next; rest != 0; rest &= rest - 1) {
            int square = Long.numberOfTrailingZeros(rest);
            if (enterBranch(square, left)) {
                visit(square, free & ~(1L << square), oneWay, left - 1);
                leaveBranch(left);
            }
        }
    }

    private static boolean isSingle(long squares) {
        return (squares & (squares - 1)) == 0;
    }

    /**
     * {@code touched}: az once dolan karenin bos komsulari. Kare dolmadan once her yer birbirine bagliydi,
     * yani bunlar hala birbirine ulasiyorsa bos karelerin tamami tek gruptur.
     */
    private boolean isOneGroup(long touched, long free) {
        long reached = touched & -touched;
        long frontier = reached;
        while ((touched & ~reached) != 0) {
            if (frontier == 0) {
                return false;
            }
            frontier = neighboursOf(frontier) & free & ~reached;
            reached |= frontier;
        }
        return true;
    }

    private long groupOf(long square, long free) {
        long reached = square;
        for (long frontier = square; frontier != 0; reached |= frontier) {
            frontier = neighboursOf(frontier) & free & ~reached;
        }
        return reached;
    }

    private long neighboursOf(long squares) {
        long result = 0;
        for (long rest = squares; rest != 0; rest &= rest - 1) {
            result |= neighbours[Long.numberOfTrailingZeros(rest)];
        }
        return result;
    }

    /** Ilerideki kapilara da simdiden bakar. {@code next} icinden mavi kare sirasini bozmayanlari birakir; 0 = bu dal cikmaz. {@code end}: bitis karesi ya da 0. */
    private long keepBlueOrder(long next, long free, long end) {
        int size = 0;
        for (long rest = free; rest != 0; rest &= rest - 1) {
            long blue = rest & -rest;
            long others = free & ~blue;
            long touched = neighbours[Long.numberOfTrailingZeros(blue)] & others;
            if (isSingle(touched) || isOneGroup(touched, others)) {
                continue;
            }
            long first = groupOf(touched & -touched, others);
            long second = others & ~first;
            if (blue == end || groupOf(second & -second, others) != second) {
                return 0;      // 3 ya da daha cok parca: mavi bir kez gecilir, hepsine ulasilamaz
            }
            next &= ~blue;     // simdi girilirse iki taraf da yarim kalir
            parts[size++] = first;
            parts[size++] = second;
        }
        if (size == 0) {
            return next;
        }
        long allowed = 0;
        for (long rest = next; rest != 0; rest &= rest - 1) {
            long square = rest & -rest;
            // Yol, her mavinin oteki tarafinda bitmek zorunda; bitis hepsinin ortak parcasinda olmali.
            long possibleEnds = end != 0 ? end : free;
            for (int i = 0; i < size; i += 2) {
                possibleEnds &= (parts[i] & square) != 0 ? parts[i + 1] : parts[i];
            }
            if (possibleEnds != 0) {
                allowed |= square;
            }
        }
        return allowed;
    }
}
