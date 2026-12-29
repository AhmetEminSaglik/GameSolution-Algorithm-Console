package game.gamerepo.player;

import game.Game;

public class Score {
    Game game;
    Player player;
    String playedTime;
    /* Geri adim atilmasi beklenmeyen yerden geri adim atilinca tekrardan geri adim kapatilacan kadar acik olur bu haliyle hesaplaniliyor*/
    private boolean lockedCounterOfMovingBackLose = true;
    long counterOfDummyBackMove = 0;
    private  long counterTotalBackStep = 0;
    long totalGameFinishedScore = 0;
    /** Biten karelerin cozumleri, simetri carpaniyla: tum tahtanin toplami (bkz. RunMapType.multiplier). */
    private long wholeBoardTotal = 0;
    int overLongTotalGameFinishedScore = 0;


    public Score(Game game, Player player) {
        this.game = game;
        this.player = player;
    }

    public void updatePlayedTime() {
        playedTime = player.getTimeKeeper().getTotalPassedTimeDuringPlayingGame();
    }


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

    public void decreaseCounterOfDummyBackMove() {
        counterOfDummyBackMove--;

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

    public void decreaseCounterTotalBackStep() {
        counterTotalBackStep--;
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
