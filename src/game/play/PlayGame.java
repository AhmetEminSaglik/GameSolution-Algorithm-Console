package game.play;

import game.Game;
import game.RunMapType;
import game.gamerepo.player.Player;
import game.gamerepo.player.Score;
import game.gamerepo.player.person.Person;
import game.location.Direction;
import game.location.Location;
import game.move.StartSquares;
import game.play.report.SquareTotalsFile;
import persistence.GridPath;
import persistence.NoOpSolutionSink;
import persistence.SolutionSink;
import persistence.checkpoint.CheckpointRecorder;
import print.BoardText;
import print.NumberText;

/** Oyunu bastan sona oynatir: yon sor, hamleyi yap, tahta dolduysa cozumu bildir. */
public class PlayGame {

    private final Game game;
    private final Player player;
    private final StartSquares startSquares;
    private final SolutionSink solutionSink;
    private final boolean recordSolutions;
    private final CheckpointRecorder checkpointRecorder;

    private long solutionIndex = 0;
    /** > 0 ise: state checkpoint'ten restore edilmis; oyuncu yerlestirilmez, solutionIndex buradan devam eder. */
    private long resumeFromIndex = 0;
    /** > 0 ise: solutionIndex bu degere ulasinca dongu kirilir (checkpoint araligi cikti). */
    private long stopAfterIndex = 0;
    private boolean completed = false;
    private String elapsedTimeText;
    private ProgressLogger progressLogger;

    public PlayGame(Game game) {
        this(game, new NoOpSolutionSink(), CheckpointRecorder.NONE);
    }

    public PlayGame(Game game, SolutionSink solutionSink, CheckpointRecorder checkpointRecorder) {
        this.game = game;
        this.player = game.getPlayer();
        this.startSquares = new StartSquares(game);
        this.solutionSink = solutionSink;
        this.recordSolutions = solutionSink.isEnabled();
        this.checkpointRecorder = checkpointRecorder;
    }

    /** Checkpoint'ten devam: game state'inin ZATEN restore edilmis oldugu varsayilir (bkz. persistence.checkpoint). */
    public void resumeFrom(long startSolutionIndex) {
        this.resumeFromIndex = startSolutionIndex;
        game.setResumed(startSolutionIndex > 0);
    }

    /** solutionIndex bu degere ulasinca donguyu kir (dahil). 0 = sinir yok. */
    public void stopAfter(long lastSolutionIndex) {
        this.stopAfterIndex = lastSolutionIndex;
    }

    /** Konsola basilan gecen sure; playGame() bitince dolar. */
    public String getElapsedTimeText() {
        return elapsedTimeText;
    }

    /** Tum baslangic kareleri tukenerek mi bitti? Araliga gore erken durunca false. */
    public boolean isCompleted() {
        return completed;
    }

    public void playGame() {
        player.startTimeKeeper();
        solutionSink.beginRun(new SolutionSink.RunInfo(game.getModel().getRowCount(), game.getModel().getColCount(),
                player.getSolutionName(), game.getRunMapType()));
        if (resumeFromIndex > 0) {
            solutionIndex = resumeFromIndex;
        } else {
            startSquares.placePlayerAt(0, 0);
        }
        progressLogger = new ProgressLogger(game, solutionIndex);
        if (recordSolutions) {
            solutionSink.onRoot(player.getLocation().getX(), player.getLocation().getY());
        }

        completed = playUntilOver();
        if (completed) {
            startSquares.finishCurrent();
        }
        finish();
    }

    /** @return true = oyun bitti; false = {@link #stopAfter} siniri doldu. */
    private boolean playUntilOver() {
        printBoardIfPersonPlays();
        while (!player.isGameOver()) {
            game.increaseRoundCounter();
            int prevStep = player.getStep();
            Direction direction = player.getInput();
            player.play(direction);
            if (recordSolutions) {
                emitMoveEvent(prevStep, direction);
            }
            recordIfSolved();
            progressLogger.onRound(game.getRoundCounter(), solutionIndex);
            if (stopAfterIndex > 0 && solutionIndex >= stopAfterIndex) {
                return false;
            }
            printBoardIfPersonPlays();
        }
        return true;
    }

    /** Tahta doldu = bir cozum bulundu. */
    private void recordIfSolved() {
        if (player.getStep() != game.getModel().getTotalSquareCount()) {
            return;
        }
        player.getScore().increaseTotalGameFinishedScore();
        player.increaseSquareTotalSolvedValue();
        solutionIndex++;
        progressLogger.onSolution(solutionIndex);
        checkpointRecorder.maybeRecord(game, solutionIndex);
        if (recordSolutions) {
            solutionSink.accept(new SolutionSink.FoundSolution(solutionIndex, extractCurrentPath()));
        }
    }

    /** Bir hamleden sonra sink'e ileri/geri/yeni-kok olayini bildirir. {@code prevStep}: hamleden onceki adim. */
    private void emitMoveEvent(int prevStep, Direction direction) {
        int step = player.getStep();
        Location location = player.getLocation();
        if (step > prevStep) {
            solutionSink.onForward(step, location.getX(), location.getY(), direction.ordinal());
        } else if (step < prevStep) {
            solutionSink.onBackward(prevStep - step);
        } else {
            solutionSink.onRoot(location.getX(), location.getY());   // baslangic karesi degisti
        }
    }

    private GridPath extractCurrentPath() {
        int cols = game.getModel().getColCount();
        int[][] cells = new int[game.getModel().getTotalSquareCount()][2];
        for (int k = 0; k < cells.length; k++) {
            int cell = game.getModel().cellAtStep(k + 1);
            cells[k][0] = cell / cols;
            cells[k][1] = cell % cols;
        }
        return new GridPath(game.getModel().getRowCount(), cols, cells[0][0], cells[0][1], cells);
    }

    private void finish() {
        Score score = player.getScore();
        solutionSink.endRun(new SolutionSink.RunResult(score.getTotalGameFinishedScore(), game.getRoundCounter(),
                score.getCounterTotalBackStep(), score.getCounterOfDummyBackMove()));
        elapsedTimeText = player.getTimeKeeper().getElapsedText();

        System.out.println(completed ? "All Solutions are DONE  ::::" : "Aralik tamamlandi, durduruldu.");
        System.out.println();
        System.out.println("Total Number Solved: " + NumberText.of(score.getTotalGameFinishedScore()));
        // Devam edilen kosuda onceki karelerin cozumleri sayacta yok, toplam eksik cikardi.
        if (completed && resumeFromIndex == 0 && game.getRunMapType() == RunMapType.UNIQUE) {
            System.out.println("Tum tahta (carpanlarla) : " + NumberText.of(score.getWholeBoardTotal()));
        }
        if (completed && resumeFromIndex == 0) {
            player.getPrintableFileTotalScoreCount().append(SquareTotalsFile.summary(game.getRunMapType(),
                    score.getTotalGameFinishedScore(), score.getWholeBoardTotal(), elapsedTimeText));
        }
        System.out.println("Elapsed time : " + elapsedTimeText);
        System.out.println("Total Back Step : " + NumberText.of(score.getCounterTotalBackStep()));
        System.out.println("Total Step : " + NumberText.of(game.getRoundCounter()));
        System.out.println("Total Dummy Back Step)  : " + NumberText.of(score.getCounterOfDummyBackMove()));
        player.getPrintableFileScore().append(summaryForFile(score));
    }

    private String summaryForFile(Score score) {
        String text = "--------------"
                + "\nSolution :" + player.getSolutionName()
                + "\nTotal played time :" + elapsedTimeText
                + "\ntotal Solved : " + NumberText.of(score.getTotalGameFinishedScore());
        if (score.getOverLongTotalGameFinishedScore() > 0) {
            text += "\nOverLong Solved : " + score.getOverLongTotalGameFinishedScore() + " * " + Long.MAX_VALUE;
        }
        text += "\nRound Counter (While loop)  : " + NumberText.of(game.getRoundCounter())
                + "\nTotal Dummy Step  : " + NumberText.of(score.getCounterOfDummyBackMove());
        if (game.getOverLongRoundCounter() > 0) {
            text += "\nOverLongRoundCounter : " + game.getOverLongRoundCounter() + " * " + Long.MAX_VALUE;
        }
        return text + "\n\n ========================================================== \n\n\n";
    }

    private void printBoardIfPersonPlays() {
        if (player instanceof Person) {
            System.out.println(BoardText.of(game.getModel().getGameSquares()));
        }
    }
}
