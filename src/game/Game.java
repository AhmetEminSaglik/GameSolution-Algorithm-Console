package game;

import game.gamerepo.Model;
import game.gamerepo.player.Player;

public class Game {
    protected long roundCounter = 0;
    private Model model;
    private Player player;
    protected int overLongRoundCounter = 0;
    private RunMapType runMapType = RunMapType.ALL;

    public Game() {
    }

    public Model getModel() {
        return model;
    }

    public void setModel(Model model) {

        this.model = model;
    }

    public RunMapType getRunMapType() {
        return runMapType;
    }

    /** Dikdortgen tahtada UNIQUE verilirse ALL'a doner (bkz. {@link RunMapType#validFor}). */
    public void setRunMapType(RunMapType runMapType) {
        this.runMapType = runMapType.validFor(model.getRowCount(), model.getColCount());
    }

    public Player getPlayer() {
        return player;
    }

    public void resetRoundCounter() {
        roundCounter = 0;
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

    public void setPlayer(Player player) {
        this.player = player;
    }

    /**
     * Checkpoint'ten geri yukleme (persistence.checkpoint). Normal oyun akisinda
     * KULLANILMAZ - sadece kaydedilmis bir cozucu state'ini aynen kurmak icin.
     */
    public void restoreRoundCounter(long roundCounter, int overLongRoundCounter) {
        this.roundCounter = roundCounter;
        this.overLongRoundCounter = overLongRoundCounter;
    }

}
