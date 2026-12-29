package game.move;

import game.Game;
import game.location.Direction;

/** Tahtada bir adim: ileri ({@link MoveForward}) ya da geri ({@link MoveBack}). */
public abstract class Move {

    protected final Game game;
    protected final MoveListener listener;

    protected Move(Game game, MoveListener listener) {
        this.game = game;
        this.listener = listener;
    }

    public abstract void play(Direction direction);
}
