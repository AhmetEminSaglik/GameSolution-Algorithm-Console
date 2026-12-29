package game.play;

import game.Game;
import game.RunMapType;
import game.gamerepo.player.Player;
import game.gamerepo.player.person.Person;
import game.location.DirectionLocation;
import game.move.Move;
import persistence.GridPath;
import persistence.NoOpSolutionSink;
import persistence.SolutionSink;
import persistence.checkpoint.CheckpointRecorder;
import print.EasylyReadNumber;
import printarray.StringFormat;

public class PlayGame {

    Game game;
    Player player;
    PrepareGame prepareGame;
    StringFormat stringFormat = new StringFormat();
    TimeCalcuation timeCalcuation;

    private final SolutionSink solutionSink;
    private final boolean recordSolutions;
    private final CheckpointRecorder checkpointRecorder;
    private long solutionIndex = 0;

    /** > 0 ise: game state disaridan checkpoint'ten restore edilmis. PrepareGame ATLANIR, solutionIndex buradan devam eder. */
    private long resumeFromIndex = 0;
    /** > 0 ise: solutionIndex bu degere ulasinca dongu kirilir (checkpoint araligi cikti). */
    private long stopAfterIndex = 0;
    private boolean stoppedEarly = false;
    private boolean completed = false;
    /** saveGameResultToScore() sirasinda hesaplanan gecen sure metni (bkz. getElapsedTimeText). */
    private String elapsedTimeText;
    private ProgressLogger progressLogger;

    public PlayGame(Game game) {
        this(game, new NoOpSolutionSink());
    }

    public PlayGame(Game game, SolutionSink solutionSink) {
        this(game, solutionSink, CheckpointRecorder.NONE);
    }

    public PlayGame(Game game, SolutionSink solutionSink, CheckpointRecorder checkpointRecorder) {
        this.game = game;
        this.solutionSink = solutionSink;
        this.recordSolutions = solutionSink.isEnabled();
        this.checkpointRecorder = checkpointRecorder;
        player = game.getPlayer();
    }

    /**
     * Checkpoint'ten devam: {@code startSolutionIndex}. game state'inin ZATEN restore
     * edilmis oldugu varsayilir (bkz. persistence.checkpoint). PrepareGame calismaz.
     */
    public void resumeFrom(long startSolutionIndex) {
        this.resumeFromIndex = startSolutionIndex;
    }

    /** solutionIndex bu degere ulasinca donguyu kir (dahil). 0 = sinir yok. */
    public void stopAfter(long lastSolutionIndex) {
        this.stopAfterIndex = lastSolutionIndex;
    }

    /** saveGameResultToScore() sonrasi konsola basilan gecen sure metniyle birebir ayni deger (bkz. TestRunLog). */
    public String getElapsedTimeText() {
        return elapsedTimeText;
    }

    /** Dongu oyun sonuna (tum baslangic kareleri tukendi) ulasarak mi bitti? Araliga gore erken durunca false. */
    public boolean isCompleted() {
        return completed;
    }

    public void playGame() {
        player.startTimeKeeper();
        solutionSink.beginRun(new SolutionSink.RunInfo(
                game.getModel().getRowCount(), game.getModel().getColCount(), player.getSolutionName(), game.getRunMapType()));

        if (resumeFromIndex > 0) {
            this.solutionIndex = resumeFromIndex;   // state disaridan restore edildi; PrepareGame atlanir
        } else {
            prepareGame = new PrepareGame(game);
        }
        progressLogger = new ProgressLogger(game, solutionIndex);
        Move moveForwardOrBack;

        printTableIfPersonPlays();
        appendFileSolutionName();

        int prevStep = player.getStep();
        if (recordSolutions) {
            solutionSink.onRoot(player.getLocation().getX(), player.getLocation().getY());
        }

        while (!player.getGameRule().isGameOver(game)) {

            game.increaseRoundCounter();
            int choose = player.getInput(game);
            moveForwardOrBack = getMoveBackOrForward(choose);
            moveForwardOrBack.move(
                    new DirectionLocation().
                            getLocationValueAccordingToEnteredValue(game, choose));

            if (recordSolutions) {
                emitMoveEvent(prevStep, choose);
            }
            prevStep = player.getStep();

            calculatePlayerTotalWinScore();
            progressLogger.onRound(game.getRoundCounter(), solutionIndex);

            if (stopAfterIndex > 0 && solutionIndex >= stopAfterIndex) {
                stoppedEarly = true;
                break;   // checkpoint araligi cikti tamamlandi
            }

//            if (game.getModel().getGameSquares()[0][0] != 1)
//                break;
//            if (player.isPrintableStepSituation() == true) {
//                printGamelastStuation(game);
//            }

            printTableIfPersonPlays();

//            printGamelastStuation(game);
//            if(player.getStep()==25){
//            }

        }

        completed = !stoppedEarly;

        solutionSink.endRun(new SolutionSink.RunResult(
                player.getScore().getTotalGameFinishedScore(),
                game.getRoundCounter(),
                player.getScore().getCounterTotalBackStep(),
                player.getScore().getCounterOfDummyBackMove()));

        System.out.println("Total Number Solved: " + getEasyReadyNumber(player.getScore().getTotalGameFinishedScore()));
        if (completed && resumeFromIndex == 0 && game.getRunMapType() == RunMapType.UNIQUE) {
            System.out.println("Tum tahta (carpanlarla) : " + getEasyReadyNumber(player.getScore().getWholeBoardTotal()));
        }
        saveGameResultToScore();
    }


    void appendFileSquareTotalSolvedValue() {

        int locationX = game.getPlayer().getLocation().getX();
        int locationY = game.getPlayer().getLocation().getY();
        long squareTotalSolvedValue = game.getPlayer().getSquareTotalSolvedValue();


        String scoreValue = new EasylyReadNumber().getReadableNumberInStringFormat(squareTotalSolvedValue);

        game.getPlayer().getPrintableFileScore().append(scoreValue);


        String text = "[" + locationX + "]" + "[" + locationY + "] = " + scoreValue + "\n";

        game.getPlayer().getPrintableFileScore().append(text);
        game.getPlayer().resetSquareTotalSolvedValue();

    }

    Move getMoveBackOrForward(int index) {
        if (index == player.getCompass().getLastLocation()) {
            return player.getPlayerMove().getMoveBack();
        }
        return player.getPlayerMove().getMoveForward();
    }

    void calculatePlayerTotalWinScore() {
        if (player.getStep() == game.getModel().getTotalSquareCount()) {
            player.getScore().increaseTotalGameFinishedScore();
            printGamelastStuation(game);   // butun map doldu (bir cozum): grid + istatistik yazdir
            player.increaseSquareTotalSolvedValue();
            solutionIndex++;
            progressLogger.onSolution(solutionIndex);
            checkpointRecorder.maybeRecord(game, solutionIndex);
            if (recordSolutions) {
                solutionSink.accept(new SolutionSink.FoundSolution(solutionIndex, extractCurrentPath()));
            }
        }
    }

    /**
     * Bir hamleden sonra sink'e ileri/geri/yeni-kok olayini bildirir.
     * {@code prevStep} hamleden onceki adim numarasi, {@code choose} secilen yon.
     */
    private void emitMoveEvent(int prevStep, int choose) {
        int curStep = player.getStep();
        if (curStep > prevStep) {
            solutionSink.onForward(curStep, player.getLocation().getX(), player.getLocation().getY(), choose);
        } else if (curStep < prevStep) {
            solutionSink.onBackward(prevStep - curStep);
        } else {
            // adim 1'de kaldi -> baslangic karesi degisti (changeStartLocationSpecialMovement)
            solutionSink.onRoot(player.getLocation().getX(), player.getLocation().getY());
        }
    }

    /**
     * Tahtadaki adim numaralarindan ({@code gameSquares[x][y] = k}) o anki tam
     * cozum yolunu cikarir. Tahta bu noktada tamamen dolu (1..N).
     */
    private GridPath extractCurrentPath() {
        int rows = game.getModel().getRowCount();
        int cols = game.getModel().getColCount();
        int[][] board = game.getModel().getGameSquares();
        int[][] cells = new int[rows * cols][2];
        for (int x = 0; x < rows; x++) {
            for (int y = 0; y < cols; y++) {
                int step = board[x][y];
                cells[step - 1][0] = x;
                cells[step - 1][1] = y;
            }
        }
        return new GridPath(rows, cols, cells[0][0], cells[0][1], cells);
    }


    void saveGameResultToScore() {
        timeCalcuation = new TimeCalcuation();
        player.getScore().updatePlayedTime();
        elapsedTimeText = timeCalcuation.getTotalPassedTime(player);
        System.out.println("Elapsed time : " + elapsedTimeText);
        System.out.println("Total Back Step : " + getEasyReadyNumber(game.getPlayer().getScore().getCounterTotalBackStep()));
        System.out.println("Total Step : " + getEasyReadyNumber(game.getRoundCounter()));
        System.out.println("Total Dummy Back Step)  : " + getEasyReadyNumber(game.getPlayer().getScore().getCounterOfDummyBackMove()));
        appendFileTotalSolvedValue();
    }

    void appendFileTotalSolvedValue() {


        long totalFinishedScore = player.getScore().getTotalGameFinishedScore();
        String scoreValue = getEasyReadyNumber(totalFinishedScore);

        String text = "--------------";
        text += "\nSolution :" + player.getSolutionName();
        text += "\nTotal played time :" + timeCalcuation.getTotalPassedTime(player);
        text += "\ntotal Solved : " + scoreValue;
        if (game.getPlayer().getScore().getOverLongTotalGameFinishedScore() > 0) {
            text += "\nOverLong Solved " + game.getPlayer().getScore().getOverLongTotalGameFinishedScore() + "   (this means that==> "
                    + game.getOverLongRoundCounter() + " * " + Long.MAX_VALUE + " + " + game.getRoundCounter() + ")";
        }

        text += "\nRound Counter (While loop)  : " + getEasyReadyNumber(game.getRoundCounter());
        text += "\nTotal Dummy Step  : " + getEasyReadyNumber(game.getPlayer().getScore().getCounterOfDummyBackMove());
        if (game.getOverLongRoundCounter() > 0) {
            text += "OverLongRoundCounter : " + game.getOverLongRoundCounter() + "   (this means that==> "
                    + game.getOverLongRoundCounter() + " * " + Long.MAX_VALUE + " + " + game.getRoundCounter() + ")";
        }


        text += "\n\n ========================================================== \n\n\n";
        game.getPlayer().getPrintableFileScore().append(text);

    }

    String getEasyReadyNumber(long number) {
        return new EasylyReadNumber().getReadableNumberInStringFormat(number);
    }

    void appendFileSolutionName() {
//        String text = ">>>>>>>>>>>>>>  " + ((Robot) player).getSolution().getClass().getSimpleName() + " : \n\n";
//        game.getPlayer().getPrintableFileScore().append(text);

    }


    void printGamelastStuation(Game game) {// todo: burasi printe ediliyordu. db'ye save edilecek. loglama icin burasi tekrar aktif edilebilir.
        /*String textWillAppendToFile = "Finished totalGame : " + getEasyReadyNumber(player.getScore().getTotalGameFinishedScore()) + "\n";
        textWillAppendToFile += "Total Step : " + getEasyReadyNumber(game.getRoundCounter()) + '\n' + "" +
                "Total Back Step : " + getEasyReadyNumber(game.getPlayer().getScore().getCounterTotalBackStep()) +
                "\nTotal Dummy Back Step : " + getEasyReadyNumber(game.getPlayer().getScore().getCounterOfDummyBackMove())+
                "\nStep : " + player.getStep() + "\n";


        textWillAppendToFile += stringFormat.getStringFormatArray(game.getModel().getGameSquares());//  print game squares
        printToFile(textWillAppendToFile);
    */}

    /** printGamelastStuation ciktisi -> "_Completed" dosyasi (getPrintableFileScore). */
    void printToFile(String text) {
        game.getPlayer().getPrintableFileScore().append(text);
    }

    void printTableIfPersonPlays(){
        if(player instanceof Person){
            printGamelastStuation(game);
        }
    }
}
