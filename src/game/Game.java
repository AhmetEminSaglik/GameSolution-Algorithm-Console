package game;

import errormessage.InvalidGameConfigException;
import game.gamerepo.Model;
import game.gamerepo.player.Player;

public class Game {

    /** Harita bir kenarinda en az bu kadar kareden olusmali. */
    public static final int MIN_MAP_SIZE = 5;

    private final Model model;
    private Player player;
    private RunMapType runMapType = RunMapType.ALL;
    private boolean resumed = false;
    private long roundCounter = 0;
    private int overLongRoundCounter = 0;

    public Game(int rowCount, int colCount) throws InvalidGameConfigException {
        if (rowCount < MIN_MAP_SIZE || colCount < MIN_MAP_SIZE) {
            throw new InvalidGameConfigException("Harita en az " + MIN_MAP_SIZE + "x" + MIN_MAP_SIZE
                    + " olmali (girilen: " + rowCount + " x " + colCount + ")");
        }
        model = new Model(rowCount, colCount);
    }

    public Model getModel() {
        return model;
    }

    public RunMapType getRunMapType() {
        return runMapType;
    }

    /** Kosu checkpoint'ten mi devam ediyor? Oyleyse ilk karenin cozum sayisi eksiktir. */
    public boolean isResumed() {
        return resumed;
    }

    public void setResumed(boolean resumed) {
        this.resumed = resumed;
    }

    /** Dikdortgen tahtada UNIQUE verilirse ALL'a doner (bkz. {@link RunMapType#validFor}). */
    public void setRunMapType(RunMapType runMapType) {
        this.runMapType = runMapType.validFor(model.getRowCount(), model.getColCount());
    }

    public Player getPlayer() {
        return player;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    public void increaseRoundCounter() {
        roundCounter++;
        if (roundCounter == Long.MAX_VALUE) {
            roundCounter = 0;
            overLongRoundCounter++;
        }
    }

    public long getRoundCounter() {
        return roundCounter;
    }

    public int getOverLongRoundCounter() {
        return overLongRoundCounter;
    }

    /** Checkpoint'ten geri yukleme (persistence.checkpoint); normal oyun akisinda kullanilmaz. */
    public void restoreRoundCounter(long roundCounter, int overLongRoundCounter) {
        this.roundCounter = roundCounter;
        this.overLongRoundCounter = overLongRoundCounter;
    }
}
