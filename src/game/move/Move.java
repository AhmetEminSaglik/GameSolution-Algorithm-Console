package game.move;

import errormessage.ErrorMessage;
import game.gamerepo.FillGameSquare;
import game.gamerepo.updategamemodel.UpdateValuesInGameModel;
import compass.Compass;
import game.Game;
import game.location.DirectionLocation;
import game.move.fundamental.MoveBack;
import game.play.SelectFirstSqaureToStart;
import game.RunMapType;
import print.EasylyReadNumber;
import validation.Validation;


public abstract class Move implements IMove { // ICalculateMove

    public Game game;
    Compass compass;
    Validation validation = new Validation();
    public UpdateValuesInGameModel updateValuesInGameModel;
    private FillGameSquare fillGameSquare;

    DirectionLocation directionLocation;
    int rowCount;
    int colCount;

    public Move(Game game) {
        this.game = game;
        compass = game.getPlayer().getCompass();
        fillGameSquare = new FillGameSquare(game);
        rowCount = game.getModel().getRowCount();
        colCount = game.getModel().getColCount();
    }

    @Override
    public boolean isRequiredToChangeStartLocation() {
        return game.getPlayer().getStep() == 1 && getClass().equals(MoveBack.class);
    }

    public final void move(DirectionLocation directionLocation) {
        prepareAllStuff();

        if (isRequiredToChangeStartLocation()) {
            changeStartLocationSpecialMovement();
        } else {
            setLocation(directionLocation);
            updateBeforeStep();
            updatePlayerStepValue();
            updateAfterStep();
            fillGameSquare.printStepInGameSquare();
        }

        if (game.getPlayer().getGameRule().isGameOver(game)) {
            appendFileSquareTotalSolvedValue();
        }
    }

    @Override
    public void updatePlayerStepValue() {
        updateValuesInGameModel.updatePlayerStepValue();
    }

    /**
     * Kare simetrisi optimizasyonu: NxN bir tahtada 8 simetri (4 donme + 4 yansima)
     * altinda esdeger olan baslangic kareleri TEKRAR hesaplanmaz. Sadece "temel bolge"
     * (0 <= y <= x <= half, half = (rowCount-1)/2) gezilir - orn. 7x7'de 49 yerine 10
     * kare. Diger 39 karenin sonucu, bu 10 kareden simetriyle (agirliklandirarak)
     * turetilir (bkz. proje notlari - toplam hesaplama ayri bir adim).
     */
    @Override
    public void changeStartLocationSpecialMovement() {
        appendFileSquareTotalSolvedValue();
        int locationX = game.getPlayer().getLocation().getX();
        int locationY = game.getPlayer().getLocation().getY();
        boolean hasNext;

        if (game.getRunMapType() == RunMapType.ALL) {
            // Tum tahta: satir satir (x, sonra y), simetri yok.
            locationX++;
            if (locationX >= rowCount) {
                locationX = 0;
                locationY++;
            }
            hasNext = locationY < colCount;
        } else {
            int half = (rowCount - 1) / 2;
            locationX++;
            if (locationX > half) {
                locationY++;
                locationX = locationY;
            }
            hasNext = locationY <= half;
        }

        if (hasNext) {

            try {

                ResetAllDataForGameAndPlayer resetData = new ResetAllDataForGameAndPlayer(game);
                resetData.clearPlayerData(game.getPlayer());
                resetData.clearGameData(game);
                SelectFirstSqaureToStart selectFirstSqaureToStart = new SelectFirstSqaureToStart(game);
                selectFirstSqaureToStart.selectSquareStart(locationX, locationY);

                selectFirstSqaureToStart.locateThePlayer();
            } catch (InterruptedException e) {
                ErrorMessage.appearFatalError(getClass(), "OYUN SIFIRLAMASINDA SORUN OLDU : " + e.getMessage());

            }
        } else {
            ErrorMessage.appearWarnings(getClass(), "Taranacak kare kalmadi (" + game.getRunMapType()
                    + ") - baslangic karesi daha fazla ilerletilemedi");
        }
    }

    void appendFileSquareTotalSolvedValue() {
//        todo: burasi, db'ye kaydedilecek kaldirildi.

        int locationX = game.getPlayer().getLocation().getX();
        int locationY = game.getPlayer().getLocation().getY();
        long squareTotalSolvedValue = game.getPlayer().getSquareTotalSolvedValue();

        String scoreValue = new EasylyReadNumber().getReadableNumberInStringFormat(squareTotalSolvedValue);

//        game.getPlayer().getPrintableFileScore().append(scoreValue);


        String text = "[" + locationX + "]" + "[" + locationY + "] = " + scoreValue + "\n";
        if (locationX == rowCount - 1) {
            text += "\n";
        }

        game.getPlayer().getPrintableFileTotalScoreCount().append(text);
        game.getPlayer().getScore().addToWholeBoardTotal(
                squareTotalSolvedValue * game.getRunMapType().multiplier(rowCount, locationX, locationY));
        game.getPlayer().resetSquareTotalSolvedValue();

    }


    @Override
    public void prepareAllStuff() {

    }

    @Override
    public void updateVisitedArea() {
        updateValuesInGameModel.updateValueVisitedArea();
    }

    @Override
    public void updatePlayerLocation() {
        updateValuesInGameModel.changePlayerLocation(getDirectionLocation());
    }

    public DirectionLocation getDirectionLocation() {
        return directionLocation;
    }

    public void setLocation(DirectionLocation directionLocation) {
        this.directionLocation = directionLocation;
    }

    @Override
    public String toString() {
        return "Move{" + "game=" + game + ", compass=" + compass + ", validation=" + validation + ", updateValuesInGameModel=" + updateValuesInGameModel + ", fillGameSquare=" + fillGameSquare + ", directionLocation=" + directionLocation + '}';
    }

    public FillGameSquare getFillGameSquare() {
        return fillGameSquare;
    }
}
