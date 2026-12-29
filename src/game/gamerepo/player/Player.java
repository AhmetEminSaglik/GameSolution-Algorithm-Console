package game.gamerepo.player;

import game.Game;
import game.gamerepo.player.robot.TimeKeeper;
import game.location.Direction;
import game.location.Location;
import game.play.PlayerMove;
import game.play.input.person.IPlayerInput;
import game.rule.BaseGameRule;
import print.PrintAble;

public abstract class Player implements UpdateableVistedDirection, PrintableEveryStepToSee {
    protected IPlayerInput iPlayerInput;
    protected PlayerMove playerMove;
    protected String name;
    protected PrintAble printableFileScore;
    protected PrintAble printableFileTotalScoreCount;
    protected boolean printAbleEveryStep;

    protected long squareTotalSolvedValue = 0;
    protected Game game;
    private boolean visitedDirections[][];
    TimeKeeper timeKeeper;
    Score score;

    public Player() {
    }

    public  void startTimeKeeper(){
        timeKeeper = new TimeKeeper();

    }

    public void setGame(Game game) {
        this.game = game;
        game.setPlayer(this);
        score = new Score(game, this);
        clearVisitedDirections();
    }

    public void clearVisitedDirections() {
        visitedDirections = new boolean[game.getModel().getTotalSquareCount()][Direction.COUNT];
    }

    public void clearStepValue() {
        step = 0;
    }


    public BaseGameRule gameRule;
    Location location = new Location();

    private int step = 0;


    public abstract BaseGameRule getGameRule();

    public void setGameRules(BaseGameRule gameRule) {
        this.gameRule = gameRule;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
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

    @Override
    public String toString() {
        return "Player{" + "location=" + location.toString() + ", step=" + step + '}';
    }

    public final Direction getInput(Game game) {
        return iPlayerInput.getInput();
    }

    /**
     * Sonuc dosyasinda "Solution :" satirinda gosterilecek etiket.
     * Robot icin secili cozum algoritmasinin adi, Person icin "Person".
     * (Onceden PlayGame icinde (Robot) cast ile aliniyordu -> Person oynayinca
     * ClassCastException firlatiyordu.)
     */
    public abstract String getSolutionName();

    @Override
    public void updateVisitedDirection(boolean sealOrUnseal, int step, Direction direction) {

    }

    public abstract void setPlayerMove();

    /** Bu adimda, bulunulan kareden o yone gidilebilir mi? Kare bos olmali ve yon bu adimda denenmemis olmali. */
    public boolean canGo(Direction direction) {
        return game.getModel().isFree(location.getX() + direction.dx, location.getY() + direction.dy)
                && !visitedDirections[step][direction.ordinal()];
    }

    public Game getGame() {
        return game;
    }

    public boolean[][] getVisitedDirections() {
        return visitedDirections;
    }

    public TimeKeeper getTimeKeeper() {
        return timeKeeper;
    }

    public Score getScore() {
        return score;
    }

    public PlayerMove getPlayerMove() {
        return playerMove;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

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

    public IPlayerInput getIPlayerInput() {
        return iPlayerInput;
    }

    public void setIPlayerInput(IPlayerInput iPlayerInput) {
        this.iPlayerInput = iPlayerInput;
    }
}
