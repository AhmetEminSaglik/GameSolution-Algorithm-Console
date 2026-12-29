package persistence.checkpoint;

import game.Game;
import game.gamerepo.player.Player;
import game.gamerepo.player.robot.solution.second.ExitMemory;
import game.gamerepo.player.robot.solution.second.SecondSolution_CalculateForwardAvailableWays;
import game.location.Direction;

import java.nio.ByteBuffer;

/**
 * Algoritma 2 cozucusunun bir cozum bulundugu andaki tam deterministik state'i.
 * Sadece getter'lardan okur; oyun nesnelerini DEGISTIRMEZ.
 *
 * Faz A: yalniz yakalama + serilestirme (DB'ye yazma icin). Geri yukleme (replay)
 * Faz B'de eklenecek.
 *
 * Not: {@code path} 1 byte/kare tutar -> hucre indeksi 0..255, yani <= 15x15 harita.
 * Daha buyugu gerekirse short'a cikarilir.
 */
public final class Algo2Snapshot {

    private final int rowSize;
    private final int colSize;
    private final int step;
    private final int dirCount;
    private final byte[] path;
    private final byte[] visitedDirs;
    private final int exitSituation;
    private final byte[] oneWayList;

    private final long roundCounter;
    private final int roundCounterOverlong;
    private final long totalSolved;
    private final int totalSolvedOverlong;
    private final long totalBackStep;
    private final long dummyBackMove;
    private final boolean lockedBackLose;

    private Algo2Snapshot(Game game) {
        Player player = game.getPlayer();
        int rows = game.getModel().getRowCount();
        int cols = game.getModel().getColCount();
        int n = rows * cols;

        this.rowSize = rows;
        this.colSize = cols;
        this.step = player.getStep();
        this.dirCount = Direction.COUNT;

        this.path = packPath(game.getModel().getGameSquares(), rows, cols, n);
        this.visitedDirs = packVisitedDirs(player.getVisitedDirections(), n, dirCount);

        ExitMemory memory = exitMemoryOf(game);
        this.exitSituation = memory.isExitLocated() ? 1 : 0;
        this.oneWayList = packOneWayList(memory);

        this.roundCounter = game.getRoundCounter();
        this.roundCounterOverlong = game.getOverLongRoundCounter();
        this.totalSolved = player.getScore().getTotalGameFinishedScore();
        this.totalSolvedOverlong = player.getScore().getOverLongTotalGameFinishedScore();
        this.totalBackStep = player.getScore().getCounterTotalBackStep();
        this.dummyBackMove = player.getScore().getCounterOfDummyBackMove();
        this.lockedBackLose = player.getScore().isLockedCounterOfMovingBackLose();
    }

    /** Cozum bulundugu anda cagir (tahta dolu, step = row*col). */
    public static Algo2Snapshot capture(Game game) {
        return new Algo2Snapshot(game);
    }

    /** 1. cozumun cikis hafizasi yok: bos sayilir. */
    private static ExitMemory exitMemoryOf(Game game) {
        return GameStateCodec.hasExitMemory(game)
                ? SecondSolution_CalculateForwardAvailableWays.memoryOf(game) : new ExitMemory(0);
    }

    // ---- serilestirme yardimcilari ----

    /** path[k] = (k+1). adimin hucre indeksi (x*cols + y). Bos kalan kareler 0. */
    private static byte[] packPath(int[][] board, int rows, int cols, int n) {
        byte[] out = new byte[n];
        for (int x = 0; x < rows; x++) {
            for (int y = 0; y < cols; y++) {
                int s = board[x][y];
                if (s >= 1 && s <= n) {
                    out[s - 1] = (byte) (x * cols + y);
                }
            }
        }
        return out;
    }

    /** visitedDirections[step][dir] -> bitset, bit index = step * dirCount + dir. */
    private static byte[] packVisitedDirs(boolean[][] vd, int n, int dirCount) {
        int totalBits = n * dirCount;
        byte[] out = new byte[(totalBits + 7) / 8];
        for (int step = 0; step < vd.length && step < n; step++) {
            boolean[] row = vd[step];
            for (int dir = 0; dir < row.length && dir < dirCount; dir++) {
                if (row[dir]) {
                    int bit = step * dirCount + dir;
                    out[bit >>> 3] |= (byte) (1 << (bit & 7));
                }
            }
        }
        return out;
    }

    /** count:int, sonra hafizadaki her adim: step:int, oneWayValue:int, compulsoryDirId:int(-1=null), exitLocatedHere:byte. */
    private static byte[] packOneWayList(ExitMemory memory) {
        ByteBuffer buf = ByteBuffer.allocate(4 + memory.size() * (4 + 4 + 4 + 1));
        buf.putInt(memory.size());
        for (int i = 0; i < memory.size(); i++) {
            Direction forced = memory.forcedAt(i);
            buf.putInt(memory.stepAt(i));
            buf.putInt(memory.oneWayCountAt(i));
            buf.putInt(forced == null ? -1 : forced.ordinal());
            buf.put((byte) (memory.isExitLocatedAt(i) ? 1 : 0));
        }
        return buf.array();
    }

    // ---- accessor'lar (writer kullanir) ----

    public int rowSize() { return rowSize; }
    public int colSize() { return colSize; }
    public int step() { return step; }
    public int dirCount() { return dirCount; }
    public byte[] path() { return path; }
    public byte[] visitedDirs() { return visitedDirs; }
    public int exitSituation() { return exitSituation; }
    public byte[] oneWayList() { return oneWayList; }
    public long roundCounter() { return roundCounter; }
    public int roundCounterOverlong() { return roundCounterOverlong; }
    public long totalSolved() { return totalSolved; }
    public int totalSolvedOverlong() { return totalSolvedOverlong; }
    public long totalBackStep() { return totalBackStep; }
    public long dummyBackMove() { return dummyBackMove; }
    public boolean lockedBackLose() { return lockedBackLose; }
}
