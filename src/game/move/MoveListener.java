package game.move;

import game.location.Direction;

/** Hamleyi yapan siniflar, hafiza tutan cozumlere buradan haber verir. */
public interface MoveListener {

    /** Ileri hamleden hemen once; oyuncu hala eski karede ve eski adimda. */
    default void beforeForward(Direction direction) {
    }

    /** Geri hamle bitince; oyuncu onceki karede ve onceki adimda. */
    default void afterBack() {
    }

    MoveListener NONE = new MoveListener() {
    };
}
