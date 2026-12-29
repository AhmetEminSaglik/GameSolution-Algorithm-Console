package game.gamerepo.player.person;

import game.Game;
import game.gameover.PersonGameOver;
import game.gamerepo.player.Player;
import game.move.MoveListener;

public class Person extends Player {

    @Override
    public void setGame(Game game) {
        super.setGame(game);
        gameOver = new PersonGameOver();
        buildMoves(MoveListener.NONE);
    }

    @Override
    public String getSolutionName() {
        return getClass().getSimpleName();
    }
}
