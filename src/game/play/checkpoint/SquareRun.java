package game.play.checkpoint;

/** Bir karenin kosusu: bitti mi, yoksa istek uzerine mi durdu; {@code state} son sayaclar. */
public record SquareRun(boolean finished, SolverState state) {
}
