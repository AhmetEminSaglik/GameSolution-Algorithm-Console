package console;

import game.Game;
import game.RunMapType;
import game.gamerepo.player.PlayerType;
import game.gamerepo.player.robot.TimeKeeper;
import game.gamerepo.player.robot.solution.SolutionAlgorithm;
import game.gamerepo.player.robot.solution.second.fast.FastSecondSolver;
import game.play.report.RunReport;
import game.play.report.RunReportWriter;
import game.play.report.SquareTotalsFile;
import persistence.DbSaveMode;
import print.NumberText;

/** 2. cozumun hizli hali: sadece sayar, DB'ye yazmaz; sonucu konsola ve run-statistic dosyasina basar. */
final class FastSecondRunner {

    private FastSecondRunner() {
    }

    static void run(Game game) {
        int row = game.getModel().getRowCount();
        int col = game.getModel().getColCount();
        if (!FastSecondSolver.supports(row, col)) {
            System.out.println("Hizli cozucu en fazla " + FastSecondSolver.MAX_SQUARES + " kare destekler (8x8): " + row + "x" + col);
            return;
        }
        FastSecondSolver solver = new FastSecondSolver(row, col, game.getRunMapType());
        SquareTotalsFile totals = SquareTotalsFile.of("2h", game.getModel().getGameMapAreaName(), () -> solver.runMapType().name());
        FastSecondSolver.Result result = solver.solve(s -> totals.append(SquareTotalsFile.line(s.x(), s.y(), row, s.solutions())));

        System.out.println();
        for (FastSecondSolver.SquareResult s : result.squares()) {
            System.out.println("(" + s.x() + "," + s.y() + ") : " + NumberText.of(s.solutions())
                    + (result.runMapType() == RunMapType.UNIQUE ? "  x" + s.multiplier() : ""));
        }
        String elapsed = TimeKeeper.format(result.elapsedNanos());
        totals.append(SquareTotalsFile.summary(result.runMapType(), result.totalSolved(), result.wholeBoardTotal(), elapsed));
        System.out.println();
        System.out.println("Total Number Solved: " + NumberText.of(result.totalSolved()));
        if (result.runMapType() == RunMapType.UNIQUE) {
            System.out.println("Tum tahta (carpanlarla) : " + NumberText.of(result.wholeBoardTotal()));
        }
        System.out.println("Elapsed time : " + elapsed);
        System.out.println("Total Back Step : " + NumberText.of(result.totalBackStep()));
        System.out.println("Total Step : " + NumberText.of(result.totalStep()));
        System.out.println("Cikmaz sokak : " + NumberText.of(result.deadEnds()));
        System.out.println();
        System.out.println(FastSecondSolver.class.getSimpleName());
        System.out.println("Game Dimension : " + row + "-" + col);
        System.out.println("----------------");

        new RunReportWriter().append(new RunReport(row + "-" + col, SolutionAlgorithm.SECOND_FAST, PlayerType.ROBOT,
                "Bastan Calistir", DbSaveMode.NONE, result.runMapType(), result.totalSolved(), elapsed,
                result.totalBackStep(), result.totalStep(), result.deadEnds()));
    }
}
