package game.gamerepo.player;

import game.Game;
import game.gameover.IGameOver;
import game.gamerepo.player.robot.TimeKeeper;
import game.location.Direction;
import game.location.Location;
import game.move.Move;
import game.move.MoveBack;
import game.move.MoveForward;
import game.move.MoveListener;
import game.play.input.person.IPlayerInput;
import print.PrintAble;

import java.util.Arrays;

public abstract class Player {

    protected Game game;
    protected IPlayerInput iPlayerInput;
    protected IGameOver gameOver;
    protected PrintAble printableFileScore = PrintAble.NONE;
    protected PrintAble printableFileTotalScoreCount = PrintAble.NONE;

    private Move moveForward;
    private Move moveBack;
    private final Location location = new Location();
    private int step = 0;
    /** {@code [adim][yon]}: o adimda hangi yonler denendi. */
    private boolean[][] visitedDirections;
    private long squareTotalSolvedValue = 0;
    private TimeKeeper timeKeeper;
    private Score score;

    public void setGame(Game game) {
        this.game = game;
        game.setPlayer(this);
        score = new Score();
        clearVisitedDirections();
    }

    protected void buildMoves(MoveListener listener) {
        moveForward = new MoveForward(game, listener);
        moveBack = new MoveBack(game, listener);
    }

    /**
     * Sonuc dosyasinda "Solution :" satirinda gosterilecek etiket.
     * Robot icin secili cozum algoritmasinin adi, Person icin "Person".
     */
    public abstract String getSolutionName();

    public boolean isGameOver() {
        return gameOver.isGameOver(game);
    }

    public Direction getInput() {
        return iPlayerInput.getInput();
    }

    public void play(Direction direction) {
        Move move = direction == Direction.BACK ? moveBack : moveForward;
        move.play(direction);
    }

    // ---- denenen yonler ----

    /** Bu adimda, bulunulan kareden o yone gidilebilir mi? Kare bos olmali ve yon bu adimda denenmemis olmali. */
    public boolean canGo(Direction direction) {
        return game.getModel().isFree(location.getX() + direction.dx, location.getY() + direction.dy)
                && !visitedDirections[step][direction.ordinal()];
    }

    public void markTried(Direction direction) {
        visitedDirections[step][direction.ordinal()] = true;
    }

    /** Bu adimdan geri donulurken: kareye baska yoldan gelinirse yonler yeniden denenebilmeli. */
    public void forgetTriedDirections() {
        if (step < visitedDirections.length) {
            Arrays.fill(visitedDirections[step], false);
        }
    }

    public void clearVisitedDirections() {
        visitedDirections = new boolean[game.getModel().getTotalSquareCount()][Direction.COUNT];
    }

    public boolean[][] getVisitedDirections() {
        return visitedDirections;
    }

    // ---- konum ve adim ----

    public Location getLocation() {
        return location;
    }

    public int getStep() {
        return step;
    }

    public void setStep(int step) {
        this.step = step;
    }

    public void increaseStep() {
        step++;
    }

    public void decreaseStep() {
        step--;
    }

    // ---- sayaclar ve sure ----

    public Score getScore() {
        return score;
    }

    public void startTimeKeeper() {
        timeKeeper = new TimeKeeper();
    }

    public TimeKeeper getTimeKeeper() {
        return timeKeeper;
    }

    /** Su anki baslangic karesinde bulunan cozum sayisi. */
    public long getSquareTotalSolvedValue() {
        return squareTotalSolvedValue;
    }

    public void increaseSquareTotalSolvedValue() {
        squareTotalSolvedValue++;
    }

    public void resetSquareTotalSolvedValue() {
        squareTotalSolvedValue = 0;
    }

    /** Checkpoint'ten devam ederken: bu karede daha once bulunmus cozum sayisi (bkz. Algo2ResumeService). */
    public void setSquareTotalSolvedValue(long squareTotalSolvedValue) {
        this.squareTotalSolvedValue = squareTotalSolvedValue;
    }

    // ---- baglantilar ----

    public Game getGame() {
        return game;
    }

    public void setIPlayerInput(IPlayerInput iPlayerInput) {
        this.iPlayerInput = iPlayerInput;
    }

    public PrintAble getPrintableFileScore() {
        return printableFileScore;
    }

    public void setPrintableFileScore(PrintAble printableFileScore) {
        this.printableFileScore = printableFileScore;
    }

    public PrintAble getPrintableFileTotalScoreCount() {
        return printableFileTotalScoreCount;
    }

    public void setPrintableFileTotalScoreCount(PrintAble printableFileTotalScoreCount) {
        this.printableFileTotalScoreCount = printableFileTotalScoreCount;
    }

    @Override
    public String toString() {
        return getSolutionName() + "{location=" + location + ", step=" + step + '}';
    }
}
