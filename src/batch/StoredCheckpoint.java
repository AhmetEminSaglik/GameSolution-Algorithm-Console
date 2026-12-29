package batch;

import game.play.checkpoint.SolverState;

/** {@code state} null ise kareye bastan baslanir. Sureler karenin basindan beri toplamdir. */
record StoredCheckpoint(SolverState state, long solveMs, long saveMs) {

    static final StoredCheckpoint START = new StoredCheckpoint(null, 0, 0);
}
