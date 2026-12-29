package game.gamerepo;

import game.Game;
import game.gamerepo.player.Player;

public class FillGameSquare {

    Game game;
    Player player;

    public FillGameSquare(Game game) {
        this.game = game;
        player = game.getPlayer();
    }

    public void printStepInGameSquare() {
        game.getModel().placeStep(player.getStep(), player.getLocation().getX(), player.getLocation().getY());
    }

}
