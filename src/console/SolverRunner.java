package console;

import game.Game;
import game.gamerepo.player.Player;
import game.gamerepo.player.PlayerType;
import game.gamerepo.player.robot.Robot;
import game.gamerepo.player.robot.solution.SolutionAlgorithm;
import game.play.PlayGame;
import game.play.report.RunReport;
import game.play.report.RunReportWriter;
import persistence.CompositeSolutionSink;
import persistence.DbConfig;
import persistence.DbSaveMode;
import persistence.JdbcSolutionSink;
import persistence.NoOpSolutionSink;
import persistence.SolutionSink;
import persistence.TrieSolutionSink;
import persistence.checkpoint.Algo2CheckpointConfig;
import persistence.checkpoint.Algo2CheckpointWriter;
import persistence.checkpoint.CheckpointRecorder;

import java.util.List;

/** Kurulmus bir oyunu, secilen DB kaydiyla oynatir ve ozetini rapora yazar. */
final class SolverRunner {

    private SolverRunner() {
    }

    static void runFromStart(Game game, DbSaveMode saveMode, boolean checkpointFlag) {
        int checkpointVersion = Algo2CheckpointConfig.load().checkpointVersion();
        PlayGame playGame = play(game, saveMode, checkpointFlag, checkpointVersion, 0, 0);
        System.out.println();
        System.out.println(game.getPlayer().getSolutionName());
        System.out.println("Game Dimension : " + game.getModel().getRowCount() + "-" + game.getModel().getColCount());
        System.out.println("----------------");
        appendRunReport(game, "Bastan Calistir", saveMode, playGame);
    }

    /** {@code from} > 0: o checkpoint'ten devam; {@code to} > 0: o cozumde dur. */
    static PlayGame play(Game game, DbSaveMode saveMode, boolean checkpointFlag, int checkpointVersion, long from, long to) {
        try (SolutionSink sink = createSolutionSink(saveMode);
             CheckpointRecorder checkpoint = createCheckpointRecorder(game, saveMode, checkpointFlag, checkpointVersion)) {
            PlayGame playGame = new PlayGame(game, sink, checkpoint);
            playGame.resumeFrom(from);
            playGame.stopAfter(to);
            playGame.playGame();
            if (playGame.isCompleted()) {
                checkpoint.markCompleted();
            }
            return playGame;
        }
    }

    static void appendRunReport(Game game, String startLabel, DbSaveMode saveMode, PlayGame playGame) {
        Player player = game.getPlayer();
        new RunReportWriter().append(new RunReport(
                game.getModel().getRowCount() + "-" + game.getModel().getColCount(),
                SolutionAlgorithm.fromOrder(algorithmId(game)),
                PlayerType.of(player),
                startLabel,
                saveMode,
                game.getRunMapType(),
                player.getScore().getTotalGameFinishedScore(),
                playGame.getElapsedTimeText(),
                player.getScore().getCounterTotalBackStep(),
                game.getRoundCounter(),
                player.getScore().getCounterOfDummyBackMove()));
    }

    /** Robotun cozum numarasi; kisi oynuyorsa null. */
    static Integer algorithmId(Game game) {
        return game.getPlayer() instanceof Robot robot ? robot.getSolution().getSolutionCreatedOrder() : null;
    }

    /**
     * DB kayit modunu {@code mode}'a gore kurar.
     *   flat       : her cozum 1 satir (path_explorer_solution).
     *   trie       : parent-child agac, ortak onek 1 kez (solution_step).
     *   checkpoint : cozum saklanmaz; state snapshot'i {@link #createCheckpointRecorder} ile yazilir.
     *   all        : flat + trie + checkpoint.
     */
    static SolutionSink createSolutionSink(DbSaveMode mode) {
        DbConfig cfg = DbConfig.load();
        switch (mode) {
            case FLAT:
                System.out.println("DB kaydi: FLAT  -> " + cfg.url());
                return new JdbcSolutionSink(cfg);
            case TRIE:
                System.out.println("DB kaydi: TRIE  -> " + cfg.url());
                return new TrieSolutionSink(cfg);
            case BOTH:
                System.out.println("DB kaydi: FLAT + TRIE  -> " + cfg.url());
                return new CompositeSolutionSink(List.of(
                        new JdbcSolutionSink(cfg), new TrieSolutionSink(cfg)));
            case ALL:
                System.out.println("DB kaydi: FLAT + TRIE + CHECKPOINT  -> " + cfg.url());
                return new CompositeSolutionSink(List.of(
                        new JdbcSolutionSink(cfg), new TrieSolutionSink(cfg)));
            case CHECKPOINT:
                System.out.println("DB kaydi: CHECKPOINT  -> " + cfg.url());
                return new NoOpSolutionSink();
            default:
                System.out.println("DB kaydi: kapali");
                return new NoOpSolutionSink();
        }
    }

    /**
     * Checkpoint kayit modu (SADECE Algoritma 2). Acilir: mod {@code checkpoint}/{@code all},
     * {@code --checkpoint} argumani ya da {@code checkpoint.enabled=true} (db.properties).
     * Aralik: {@code checkpoint.interval.<R>x<C>}, yoksa {@code checkpoint.interval.default}.
     */
    static CheckpointRecorder createCheckpointRecorder(Game game, DbSaveMode mode, boolean checkpointFlag, int checkpointVersion) {
        Algo2CheckpointConfig config = Algo2CheckpointConfig.load();
        boolean on = mode == DbSaveMode.CHECKPOINT || mode == DbSaveMode.ALL || checkpointFlag || config.isEnabled();
        if (!on) {
            return CheckpointRecorder.NONE;
        }
        Integer algorithmId = algorithmId(game);
        if (algorithmId == null || algorithmId != 2) {
            System.out.println("Checkpoint: yalniz Algoritma 2 icin -> kapali");
            return CheckpointRecorder.NONE;
        }
        DbConfig db = DbConfig.load();
        Algo2CheckpointWriter writer = new Algo2CheckpointWriter(db, config,
                game.getModel().getRowCount(), game.getModel().getColCount(), algorithmId, checkpointVersion, game.getRunMapType());
        System.out.println("Checkpoint: ACIK  run=" + writer.solvingRunId() + "  checkpoint_version=" + writer.checkpointVersion()
                + "  her " + writer.interval() + " cozumde bir  -> " + db.url());
        return writer;
    }
}
