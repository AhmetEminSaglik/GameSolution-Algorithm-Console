package game.gamerepo.player;

/** Kosunun sayaclari. */
public class Score {

    /** true iken ilk geri adim "bosa" sayilir; ileri adim kilitler, cozum ya da ilk geri adim acar. */
    private boolean lockedCounterOfMovingBackLose = true;
    private long counterOfDummyBackMove = 0;
    private long counterTotalBackStep = 0;
    private long totalGameFinishedScore = 0;
    private int overLongTotalGameFinishedScore = 0;
    /** Biten karelerin cozumleri, simetri carpaniyla: tum tahtanin toplami (bkz. RunMapType.multiplier). */
    private long wholeBoardTotal = 0;

    public long getTotalGameFinishedScore() {
        return totalGameFinishedScore;
    }

    public void increaseTotalGameFinishedScore() {
        totalGameFinishedScore++;
        if (totalGameFinishedScore == Long.MAX_VALUE) {
            totalGameFinishedScore = 0;
            overLongTotalGameFinishedScore++;
        }
    }

    public long getWholeBoardTotal() {
        return wholeBoardTotal;
    }

    public void addToWholeBoardTotal(long solutions) {
        wholeBoardTotal += solutions;
    }

    public int getOverLongTotalGameFinishedScore() {
        return overLongTotalGameFinishedScore;
    }

    public void increaseCounterOfDummyBackMove() {
        counterOfDummyBackMove++;
    }

    public boolean isLockedCounterOfMovingBackLose() {
        return lockedCounterOfMovingBackLose;
    }

    public void lockCounterOfMovingBackLose() {
        lockedCounterOfMovingBackLose = true;
    }

    public void unlockCounterOfMovingBackLose() {
        lockedCounterOfMovingBackLose = false;
    }

    public long getCounterOfDummyBackMove() {
        return counterOfDummyBackMove;
    }

    public void increaseCounterTotalBackStep() {
        counterTotalBackStep++;
    }

    public long getCounterTotalBackStep() {
        return counterTotalBackStep;
    }

    /**
     * Checkpoint'ten geri yukleme (persistence.checkpoint). Normal oyun akisinda
     * KULLANILMAZ.
     */
    public void restoreCounters(long totalGameFinishedScore, int overLongTotalGameFinishedScore,
                                long counterTotalBackStep, long counterOfDummyBackMove,
                                boolean lockedCounterOfMovingBackLose) {
        this.totalGameFinishedScore = totalGameFinishedScore;
        this.overLongTotalGameFinishedScore = overLongTotalGameFinishedScore;
        this.counterTotalBackStep = counterTotalBackStep;
        this.counterOfDummyBackMove = counterOfDummyBackMove;
        this.lockedCounterOfMovingBackLose = lockedCounterOfMovingBackLose;
    }
}
