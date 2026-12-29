package game.play.checkpoint;

import java.util.function.Supplier;

/** Cozucu, durabilecegi her noktada sorar: simdi kaydedeyim mi, durayim mi? */
public interface SquareWatcher {

    boolean isDue(long solutions);

    /**
     * {@code state} cagri icinde bir kez okunur; hazirlanma suresi de kayit suresinden sayilsin diye Supplier.
     *
     * @return true = cozucu dursun.
     */
    boolean save(Supplier<SolverState> state);
}
