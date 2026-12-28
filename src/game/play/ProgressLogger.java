package game.play;

import game.Game;
import print.EasylyReadNumber;

/**
 * Uzun kosularda "hizli mi yavas mi gidiyor" gorulsun diye konsola ilerleme basar:
 * her {@link #SOLUTION_INTERVAL} cozumde bir; o kadar surede cozum gelmezse en gec
 * yaklasik {@link #MAX_SILENCE_NANOS} sonra. Sadece konsol, cozucunun state'ine dokunmaz.
 */
class ProgressLogger {

    /** Kac cozumde bir satir basilsin. */
    private static final long SOLUTION_INTERVAL = 100_000;
    /** Bu kadar sure hic satir basilmadiysa cozum sayisina bakmadan bas. */
    private static final long MAX_SILENCE_NANOS = 30_000_000_000L;
    /** Saate her turda bakmak pahali; 2^20 (~1 milyon) turda bir bakilir. */
    private static final long CLOCK_CHECK_MASK = (1L << 20) - 1;

    private final Game game;
    private final EasylyReadNumber number = new EasylyReadNumber();
    private final long startNanos = System.nanoTime();
    private final long startSolutionIndex;
    private long lastNanos = startNanos;
    private long lastSolutionIndex;

    /** {@code startSolutionIndex}: checkpoint'ten devamda baslangic degeri; hiz sadece bu oturumdan hesaplanir. */
    ProgressLogger(Game game, long startSolutionIndex) {
        this.game = game;
        this.startSolutionIndex = startSolutionIndex;
        this.lastSolutionIndex = startSolutionIndex;
    }

    void onSolution(long solutionIndex) {
        if (solutionIndex % SOLUTION_INTERVAL == 0) {
            print(solutionIndex, System.nanoTime());
        }
    }

    void onRound(long solutionIndex) {
        if ((game.getRoundCounter() & CLOCK_CHECK_MASK) == 0) {
            long now = System.nanoTime();
            if (now - lastNanos >= MAX_SILENCE_NANOS) {
                print(solutionIndex, now);
            }
        }
    }

    private void print(long solutionIndex, long now) {
        System.out.println("[ilerleme] cozum=" + number.getReadableNumberInStringFormat(solutionIndex)
                + " | sure=" + formatDuration(now - startNanos)
                + " | hiz=" + perSecond(solutionIndex - startSolutionIndex, now - startNanos) + " cozum/sn"
                + " (son aralik " + perSecond(solutionIndex - lastSolutionIndex, now - lastNanos) + ")"
                + " | hamle=" + number.getReadableNumberInStringFormat(game.getRoundCounter())
                + " | geri=" + number.getReadableNumberInStringFormat(game.getPlayer().getScore().getCounterTotalBackStep())
                + " | baslangic karesi=" + startSquare());
        lastNanos = now;
        lastSolutionIndex = solutionIndex;
    }

    private String perSecond(long count, long nanos) {
        return number.getReadableNumberInStringFormat(Math.round(count * 1e9 / Math.max(1, nanos)));
    }

    private static String formatDuration(long nanos) {
        long seconds = nanos / 1_000_000_000L;
        return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    /** Tahtada 1. adimin durdugu kare. */
    private String startSquare() {
        int[][] board = game.getModel().getGameSquares();
        for (int x = 0; x < board.length; x++) {
            for (int y = 0; y < board[x].length; y++) {
                if (board[x][y] == 1) {
                    return "(" + x + "," + y + ")";
                }
            }
        }
        return "?";
    }
}
