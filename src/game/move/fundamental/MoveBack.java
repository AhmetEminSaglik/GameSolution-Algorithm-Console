package game.move.fundamental;

import game.Game;
import game.gamerepo.GameModelProcess;
import game.gamerepo.updategamemodel.UpdateForMovedBack;
import game.location.Direction;
import game.move.Move;
import game.move.MoveListener;
import trace.Trace;


public class MoveBack extends Move {

    private final MoveListener listener;

    public MoveBack(Game game) {
        this(game, MoveListener.NONE);
    }

    public MoveBack(Game game, MoveListener listener) {
        super(game);
        this.listener = listener;
        updateValuesInGameModel = new UpdateForMovedBack(game);
    }

    @Override
    public void updateVisitedDirection() {
        if (Trace.ENABLED) Trace.log("back", "step=" + game.getPlayer().getStep()
                + " dummy=" + game.getPlayer().getScore().getCounterOfDummyBackMove());
        if (game.getPlayer().getStep() == game.getModel().getTotalSquareCount()) {
            game.getPlayer().getScore().unlockCounterOfMovingBackLose();
//            System.out.println("geri adim atma kilidi acildi");
        }

       if (game.getPlayer().getScore().isLockedCounterOfMovingBackLose()) {
//            printGamelastStuation(game);
            game.getPlayer().getScore().increaseCounterOfDummyBackMove();
            game.getPlayer().getScore().unlockCounterOfMovingBackLose();

        }
        /* Ozel RoundCounter : geri adim atmaya baslandiktan sonra, eger ileri adim atilirsa  ve oyun bitmeden tekrardan geri adim atilmaya baslanirsa o zaman bu deger
        artmaya baslayacak. Amac Cozum bulamadan atilan geri adim sayisini hesaplayip verim oranini bulmak
        * */
        clearAllDirectionBeforeGoBack();
    }

    void clearAllDirectionBeforeGoBack() {
        for (Direction direction : Direction.FORWARD) {
            updateValuesInGameModel.updateValueVisitedDirection(direction);
        }
    }

    /** Bir onceki adimin durdugu kareye doner. */
    @Override
    public void updatePlayerLocation() {
        GameModelProcess process = new GameModelProcess(game);
        process.calculateIndexOfGivenStepInGameSquareArrays(game.getPlayer().getStep());
        game.getPlayer().getLocation().setX(process.getX());
        game.getPlayer().getLocation().setY(process.getY());
    }

    @Override
    public void updateBeforeStep() {

        updateVisitedArea();
        updateVisitedDirection();
        removeMaxStepBeforeGoingLastStep();
    }

    /** 1. adimdan geri gidilemez: bu baslangic karesi bitti, siradakine gecilir. */
    @Override
    public boolean isRequiredToChangeStartLocation() {
        return game.getPlayer().getStep() == 1;
    }

    @Override
    public void updateAfterStep() {
        updatePlayerLocation();
        listener.afterBack();
    }

    void removeMaxStepBeforeGoingLastStep() {
        new GameModelProcess(game).deleteMaxStep(game.getPlayer().getStep());
    }

    /*void printGamelastStuation(Game game) {

        String textWillAppendToFile = " Finished totalGame : " + game.getPlayer().getScore().getTotalGameFinishedScore() + "\n";
        textWillAppendToFile += "RoundCounter : " + game.getRoundCounter() + '\n' + "" +
                "Counter of moving back " +game.getPlayer().getScore().getCounterOfMovingBackLose()+"\n"+
                "Step : " + game.getPlayer().getStep() + "\n";


        textWillAppendToFile += new StringFormat().getStringFormatArray(game.getModel().getGameSquares());//  print game squares
        System.out.println(textWillAppendToFile);
        System.out.println();
//        printToFile(textWillAppendToFile);
    }*/

    @Override
    public String toString() {
        return "MoveBack{}";
    }
}
