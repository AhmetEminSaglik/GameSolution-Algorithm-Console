package console;

import game.Game;
import game.RunMapType;
import game.gamerepo.player.person.Person;
import game.gamerepo.player.robot.Robot;
import game.gamerepo.player.robot.solution.SolutionAlgorithm;
import game.gamerepo.player.robot.solution.first.FirstSolution_Combination;
import game.gamerepo.player.robot.solution.second.SecondSolution_CalculateForwardAvailableWays;
import game.play.input.person.PersonInput;
import persistence.DbSaveMode;

/** Bir kosu: sorulari sor, oyunu kur, ilgili calistiriciya ver. */
public final class GameConsole {

    private GameConsole() {
    }

    public static void runOnce(String[] args) {
        CliOptions options = CliOptions.parse(args);
        Game game = ConsoleMenu.askGame();

        if (ConsoleMenu.askIsPerson()) {
            Person person = new Person();
            person.setGame(game);
            person.setIPlayerInput(new PersonInput(game));
            SolverRunner.runFromStart(game, askSaveMode(options), options.checkpoint());
            return;
        }

        ConsoleMenu.Algorithm algorithm = ConsoleMenu.askAlgorithm();
        SolutionAlgorithm bitboard = switch (algorithm) {
            case SECOND_FAST -> SolutionAlgorithm.SECOND_FAST;
            case THIRD -> SolutionAlgorithm.THIRD;
            case THIRD_FAST -> SolutionAlgorithm.THIRD_FAST;
            case THIRD_GROUPS -> SolutionAlgorithm.THIRD_GROUPS;
            default -> null;
        };
        if (bitboard != null) {
            if (options.checkpoint() || options.saveMode() != null && options.saveMode() != DbSaveMode.NONE) {
                System.out.println("[UYARI] Bu cozucu sadece sayar, DB'ye kayit YAPILMAYACAK.");
            }
            chooseRunMapType(game, options);
            BitboardRunner.run(game, bitboard);
            return;
        }

        Robot robot = new Robot();
        robot.setGame(game);
        robot.setSolution(algorithm == ConsoleMenu.Algorithm.FIRST
                ? new FirstSolution_Combination(game)
                : new SecondSolution_CalculateForwardAvailableWays(game));

        boolean resume = algorithm == ConsoleMenu.Algorithm.SECOND && options.saveMode() == null
                && ConsoleMenu.askResumeFromCheckpoint();
        DbSaveMode saveMode = askSaveMode(options);
        chooseRunMapType(game, options);

        if (resume) {
            CheckpointConsole.resume(game, saveMode, options.checkpoint());
        } else {
            SolverRunner.runFromStart(game, saveMode, options.checkpoint());
        }
    }

    private static DbSaveMode askSaveMode(CliOptions options) {
        return options.saveMode() != null ? options.saveMode() : ConsoleMenu.askSaveMode();
    }

    /** Dikdortgende simetri taramasi gecersiz oldugu icin sorulmaz. */
    private static void chooseRunMapType(Game game, CliOptions options) {
        if (game.getModel().getRowCount() != game.getModel().getColCount()) {
            System.out.println("Dikdortgen tahta: tum kareler (ALL) gezilecek.");
            game.setRunMapType(RunMapType.ALL);
            return;
        }
        game.setRunMapType(options.runMapType() != null ? options.runMapType() : ConsoleMenu.askRunMapType());
    }
}
