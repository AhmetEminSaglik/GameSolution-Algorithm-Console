package persistence.checkpoint;

import game.Game;
import game.gamerepo.player.Player;
import game.gamerepo.player.robot.solution.second.ExitMemory;
import game.gamerepo.player.robot.solution.second.SecondSolution_CalculateForwardAvailableWays;
import game.location.Direction;

import java.nio.ByteBuffer;

/**
 * Bir {@link Algo2CheckpointRow}'u taze bir {@code Game}/{@code Robot} uzerine uygular:
 * checkpoint alindigi andaki cozucu state'ini AYNEN kurar. Ardindan replay loop
 * (bkz. {@link Algo2ReplayEngine}) deterministik olarak devam eder.
 *
 * {@link Algo2Snapshot} serilestirmesinin tam tersi.
 */
final class Algo2StateRestorer {

    private Algo2StateRestorer() {
    }

    static void restore(Game game, Algo2CheckpointRow row) {
        Player player = game.getPlayer();
        int rows = game.getModel().getRowCount();
        int cols = game.getModel().getColCount();
        int n = rows * cols;

        // 1) tahta + ziyaret edilen alanlar  (path[k] = (k+1). adimin hucre indeksi)
        int[][] board = new int[rows][cols];
        boolean[][] visitedAreas = new boolean[rows][cols];
        int lastCell = -1;
        for (int k = 0; k < row.step() && k < n; k++) {
            int cell = row.path()[k] & 0xFF;
            int x = cell / cols;
            int y = cell % cols;
            board[x][y] = k + 1;
            visitedAreas[x][y] = true;
            lastCell = cell;
        }
        game.getModel().setGameSquares(board);
        game.getModel().setVisitedAreas(visitedAreas);

        // 2) adim + konum
        player.setStep(row.step());
        if (lastCell >= 0) {
            player.getLocation().setX(lastCell / cols);
            player.getLocation().setY(lastCell % cols);
        }

        // 3) visitedDirections[step][dir] bitset
        boolean[][] vd = player.getVisitedDirections();
        for (boolean[] r : vd) {
            java.util.Arrays.fill(r, false);
        }
        int dirCount = row.dirCount();
        int totalBits = n * dirCount;
        byte[] bits = row.visitedDirs();
        for (int bit = 0; bit < totalBits; bit++) {
            if ((bits[bit >>> 3] & (1 << (bit & 7))) != 0) {
                int step = bit / dirCount;
                int dir = bit % dirCount;
                if (step < vd.length && dir < vd[step].length) {
                    vd[step][dir] = true;
                }
            }
        }

        // 4) ExitMemory: bitis karesi bulundu mu + tek girisli adimlar
        ExitMemory memory = SecondSolution_CalculateForwardAvailableWays.memoryOf(game);
        memory.reset(row.exitSituation() == 1);
        unpackOneWayList(row.oneWayList(), memory);

        // 5) sayaclar (metrik surekliligi)
        game.restoreRoundCounter(row.roundCounter(), row.roundCounterOverlong());
        player.getScore().restoreCounters(
                row.totalSolved(), row.totalSolvedOverlong(),
                row.totalBackSteps(), row.dummyBackSteps(), row.lockedBackLose());
    }

    /** int count, sonra her adim: int step, int oneWayValue, int compulsoryDirId(-1=null), byte exitLocatedHere. */
    private static void unpackOneWayList(byte[] data, ExitMemory memory) {
        if (data == null || data.length < 4) {
            return;
        }
        ByteBuffer buf = ByteBuffer.wrap(data);
        int count = buf.getInt();
        for (int i = 0; i < count; i++) {
            int step = buf.getInt();
            int oneWayCount = buf.getInt();
            int directionId = buf.getInt();
            boolean exitLocatedHere = buf.get() != 0;
            memory.push(step, oneWayCount, directionId < 0 ? null : Direction.values()[directionId], exitLocatedHere);
        }
    }
}
