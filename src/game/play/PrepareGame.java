package game.play;

import game.Game;

public class PrepareGame {

    Game game;
    SelectFirstSqaureToStart selectFirstSqaureToStart;

    public PrepareGame(Game game) {

        fillNullReferans(game);
        prepareToPlay();

    }

    void fillNullReferans(Game game) {
        this.game = game;

        selectFirstSqaureToStart = new SelectFirstSqaureToStart(game);
    }

    void prepareToPlay() {
        selectFirstSqaureToStart.selectSquareStart(0, 0);
        selectFirstSqaureToStart.locateThePlayer();
    }

}
