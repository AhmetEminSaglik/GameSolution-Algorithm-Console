package batch;

import game.RunMapType;
import game.gamerepo.player.robot.solution.bitboard.BitboardSolver;
import game.gamerepo.player.robot.solution.first.FirstSolution_Combination;
import game.gamerepo.player.robot.solution.second.SecondSolution_CalculateForwardAvailableWays;
import game.gamerepo.player.robot.solution.second.fast.FastSecondSolver;
import game.gamerepo.player.robot.solution.third.FastThirdSolver;
import game.gamerepo.player.robot.solution.third.ThirdSolver;
import game.gamerepo.player.robot.solution.third.WideThirdSolver;
import game.play.GameSquareSolver;
import game.play.checkpoint.SolverState;
import game.play.checkpoint.SquareRun;
import game.play.checkpoint.SquareWatcher;

/** Sirali kosuda secilebilen algoritmalar. {@code code}: {@code solving_algorithm.code}, degistirilmemeli. */
public enum BatchAlgorithm {
    FIRST("1", "FirstSolution_Combination"),
    SECOND("2", "SecondSolution_CalculateForwardAvailableWays"),
    SECOND_FAST("2h", "FastSecondSolver"),
    THIRD("3", "ThirdSolver"),
    THIRD_FAST("3h", "FastThirdSolver"),
    THIRD_GROUPS("3m", "ThirdSolver_GroupRules");

    /** Bitboard cozuculer bundan az bos karesi kalan dali bolmeden cozer (saniyenin altinda). */
    private static final int BRANCH_LEFT = 28;

    private final String key;
    private final String code;

    BatchAlgorithm(String key, String code) {
        this.key = key;
        this.code = code;
    }

    public String key() {
        return key;
    }

    public String code() {
        return code;
    }

    /** 2h, 3h ve 3m tahtayi tek long'da tutar, 8x8'den buyugune sigmaz. */
    boolean supports(int size) {
        return BitboardSolver.supports(size, size) || this != SECOND_FAST && this != THIRD_FAST && this != THIRD_GROUPS;
    }

    public static BatchAlgorithm parse(String raw) {
        for (BatchAlgorithm algorithm : values()) {
            if (algorithm.key.equalsIgnoreCase(raw.trim())) {
                return algorithm;
            }
        }
        throw new IllegalArgumentException("Bilinmeyen algoritma: '" + raw + "' (1, 2, 2h, 3, 3h, 3m)");
    }

    /** {@code everySolution}: her cozum ayri checkpoint olacak, dallar sonuna kadar bolunur. */
    SquareRun solve(int size, int x, int y, SolverState from, boolean everySolution, SquareWatcher watcher) {
        int branchLeft = everySolution ? 1 : BRANCH_LEFT;
        return switch (this) {
            case FIRST -> new GameSquareSolver(size, size, FirstSolution_Combination::new).solveSquare(x, y, from, watcher);
            case SECOND -> new GameSquareSolver(size, size, SecondSolution_CalculateForwardAvailableWays::new)
                    .solveSquare(x, y, from, watcher);
            case SECOND_FAST -> bitboard(new FastSecondSolver(size, size, RunMapType.ALL), x, y, from, branchLeft, watcher);
            case THIRD -> bitboard(BitboardSolver.supports(size, size)
                    ? new ThirdSolver(size, size, RunMapType.ALL, false)
                    : new WideThirdSolver(size, size, RunMapType.ALL), x, y, from, branchLeft, watcher);
            case THIRD_FAST -> bitboard(new FastThirdSolver(size, size, RunMapType.ALL), x, y, from, branchLeft, watcher);
            case THIRD_GROUPS -> bitboard(new ThirdSolver(size, size, RunMapType.ALL, true), x, y, from, branchLeft, watcher);
        };
    }

    private static SquareRun bitboard(BitboardSolver solver, int x, int y, SolverState from, int branchLeft, SquareWatcher watcher) {
        return solver.solveSquare(x, y, from, branchLeft, watcher);
    }
}
