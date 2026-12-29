package game.gamerepo.player.robot.solution.third;

import game.RunMapType;
import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;
import game.location.Direction;

/**
 * {@link ThirdSolver}'in 9x9 ve 10x10 hali: kurallar ve sayaclar ayni, tahta iki {@code long}'da durur
 * ({@code low}: ilk 64 kare, {@code high}: gerisi). Ayri sinif, cunku tek long'a sigan tahtalar yavaslamasin.
 */
public class WideThirdSolver extends BitboardSolver {

    /** 10x10; checkpoint yolunda kare basina 1 byte var. */
    public static final int MAX_WIDE_SQUARES = 100;

    private final long[] lowNeighbours;
    private final long[] highNeighbours;

    public WideThirdSolver(int rows, int cols, RunMapType requested) {
        super(rows, cols, requested, MAX_WIDE_SQUARES);
        int squares = rows * cols;
        lowNeighbours = new long[squares];
        highNeighbours = new long[squares];
        for (int square = 0; square < squares; square++) {
            for (Direction direction : Direction.FORWARD) {
                int x = square / cols + direction.dx;
                int y = square % cols + direction.dy;
                if (x >= 0 && y >= 0 && x < rows && y < cols) {
                    int to = x * cols + y;
                    lowNeighbours[square] |= lowBit(to);
                    highNeighbours[square] |= highBit(to);
                }
            }
        }
    }

    private static long lowBit(int square) {
        return square < Long.SIZE ? 1L << square : 0;
    }

    private static long highBit(int square) {
        return square < Long.SIZE ? 0 : 1L << (square - Long.SIZE);
    }

    private static int first(long low, long high) {
        return low != 0 ? Long.numberOfTrailingZeros(low) : Long.SIZE + Long.numberOfTrailingZeros(high);
    }

    private static int count(long low, long high) {
        return Long.bitCount(low) + Long.bitCount(high);
    }

    /** {@code ignored}: 64 kareyi asan tahta tek long'a sigmaz, bos kareler burada kurulur. */
    @Override
    protected void solveFrom(int start, long ignored, int left) {
        long low = 0;
        long high = 0;
        for (int square = 0; square <= left; square++) {
            if (square != start) {
                low |= lowBit(square);
                high |= highBit(square);
            }
        }
        long oneWayLow = 0;
        long oneWayHigh = 0;
        for (int square = 0; square <= left; square++) {
            if (square != start && count(lowNeighbours[square] & low, highNeighbours[square] & high) == 1) {
                oneWayLow |= lowBit(square);
                oneWayHigh |= highBit(square);
            }
        }
        visit(start, low, high, oneWayLow, oneWayHigh, left);
    }

    private void visit(int square, long low, long high, long oneWayLow, long oneWayHigh, int left) {
        forwardSteps++;
        progress.onRound(forwardSteps, solutions);
        if (left == 0) {
            solutions++;
            progress.onSolution(solutions);
        } else {
            moveOn(lowNeighbours[square] & low, highNeighbours[square] & high, low, high,
                    oneWayLow & low, oneWayHigh & high, left);
        }
        backSteps++;
    }

    private void moveOn(long nextLow, long nextHigh, long low, long high, long oneWayLow, long oneWayHigh, int left) {
        if ((nextLow | nextHigh) == 0) {
            deadEnds++;
            return;
        }
        if (left == 1) {
            visit(first(nextLow, nextHigh), 0, 0, 0, 0, 0);
            return;
        }
        for (long restLow = nextLow, restHigh = nextHigh; (restLow | restHigh) != 0; ) {
            int square = first(restLow, restHigh);
            restLow &= ~lowBit(square);
            restHigh &= ~highBit(square);
            int ways = count(lowNeighbours[square] & low, highNeighbours[square] & high);
            if (ways == 0) {
                deadEnds++;
                return;
            }
            if (ways == 1) {
                oneWayLow |= lowBit(square);
                oneWayHigh |= highBit(square);
            }
        }
        int oneWayCount = count(oneWayLow, oneWayHigh);
        if (oneWayCount > 2 || count(oneWayLow & ~nextLow, oneWayHigh & ~nextHigh) > 1) {
            deadEnds++;
            return;
        }
        if (oneWayCount == 2) {
            nextLow &= oneWayLow;
            nextHigh &= oneWayHigh;
        }
        while ((nextLow | nextHigh) != 0) {
            int square = first(nextLow, nextHigh);
            nextLow &= ~lowBit(square);
            nextHigh &= ~highBit(square);
            if (enterBranch(square, left)) {
                visit(square, low & ~lowBit(square), high & ~highBit(square), oneWayLow, oneWayHigh, left - 1);
                leaveBranch(left);
            }
        }
    }
}
