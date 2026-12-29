package console;

import game.Game;
import game.RunMapType;
import game.gamerepo.player.Player;
import game.play.PlayGame;
import persistence.DbConfig;
import persistence.DbSaveMode;
import persistence.checkpoint.Algo2CheckpointConfig;
import persistence.checkpoint.Algo2ResumeService;
import persistence.checkpoint.CheckpointSummary;
import persistence.checkpoint.CheckpointVersionInfo;
import print.NumberText;
import utility.ConsoleInput;

import java.util.List;

/** Checkpoint listesi ve secilen checkpoint'ten devam etme (yalniz 2. cozum). */
final class CheckpointConsole {

    private static final int ALGORITHM_ID = 2;

    private CheckpointConsole() {
    }

    /**
     * Checkpoint'leri listeler, kullanicidan aralik alir; {@code #from} checkpoint'ini
     * game'e restore edip cozucuyu {@link PlayGame} ile oradan oynatir, {@code #to}
     * cozumune gelince durur (checkpoint yazimi ACIK - bkz. asagi). Cikti tamamen
     * cozucunun kendi loglarindan + PlayGame'in kosu sonu istatistiginden gelir.
     *
     * Aralik girdisi (N, M = CHECKPOINT NO = solution_index/interval, liste sirasi
     * DEGIL - bkz. printCheckpointList):
     *   "N-M"  → N. checkpoint'ten M. checkpoint'in solution_index'ine kadar.
     *            M'nin DB'de ONCEDEN VAR OLMASI GEREKMEZ (henuz kesfedilmemis olabilir
     *            ya da aradaki bir bosluk olabilir - resume calisirken doldurulur).
     *   "N" / "N-"  → N. checkpoint'ten (cozucu dogal olarak bitene kadar) sona kadar.
     *   bos    → listedeki EN KUCUK checkpoint'ten sona kadar.
     * N'in DB'de GERCEKTEN VAR OLMASI SART (restore edilecek state'in kaynagi).
     * Yoksa/gecersizse hata basilip liste TEKRAR gosterilir (tekrar denenebilir).
     */
    static void resume(Game game, DbSaveMode saveMode, boolean checkpointFlag) {
        int row = game.getModel().getRowCount();
        int col = game.getModel().getColCount();
        int interval = Algo2CheckpointConfig.load().intervalFor(row, col);
        int checkpointVersion = selectCheckpointVersion(row, col, game.getRunMapType());
        if (checkpointVersion < 0) {
            return;
        }

        while (true) {
            List<CheckpointSummary> cps;
            try {
                cps = Algo2ResumeService.list(row, col, ALGORITHM_ID, checkpointVersion, game.getRunMapType(), DbConfig.load());
            } catch (RuntimeException e) {
                System.err.println("[checkpoint][WARN] liste alinamadi: " + e.getMessage());
                return;
            }
            System.out.print("Liste:  1) Hepsini goster   2) Sadece eksikleri goster: ");
            boolean missingOnly = ConsoleInput.readLine().trim().equals("2");
            if (!printCheckpointList(cps, row, col, interval, checkpointVersion, missingOnly)) {
                return;
            }
            System.out.print("Aralik (N-M / N / bos = hepsi, N/M = checkpoint no): ");
            String in = ConsoleInput.readLine().trim();

            long fromNo;
            Long toNo = null;   // null = sona kadar
            try {
                if (in.isEmpty()) {
                    fromNo = cps.get(0).solutionIndex() / interval;
                } else {
                    int dash = in.indexOf('-');
                    if (dash < 0) {
                        fromNo = Long.parseLong(in.trim());
                    } else {
                        fromNo = Long.parseLong(in.substring(0, dash).trim());
                        String rest = in.substring(dash + 1).trim();
                        if (!rest.isEmpty()) {
                            toNo = Long.parseLong(rest);
                        }
                    }
                }
            } catch (NumberFormatException e) {
                System.out.println("[checkpoint] gecersiz aralik: '" + in + "'. Tekrar dene.\n");
                continue;
            }

            long from = fromNo * interval;
            boolean fromExists = cps.stream().anyMatch(c -> c.solutionIndex() == from);
            if (!fromExists) {
                System.out.println("[checkpoint] #" + fromNo + " (solution_index=" + from + ") DB'de yok. Tekrar dene.\n");
                continue;
            }
            long to = (toNo == null) ? 0 : toNo * interval;   // 0 = sona kadar; to'nun DB'de olmasi SART DEGIL

            // #from checkpoint'ini restore et, cozucuyu oradan oynat, #to'da dur.
            if (!Algo2ResumeService.restoreInto(game, ALGORITHM_ID, checkpointVersion, from, DbConfig.load())) {
                System.out.println("[checkpoint] restore basarisiz. Tekrar dene.\n");
                continue;
            }

            // "Current session" (bu oturumda) delta'lari icin restore hemen sonrasi
            // baslangic degerleri - DB'ye/dosyaya YAZILMAZ, sadece konsola basilir.
            Player player = game.getPlayer();
            long startTotalSolved = player.getScore().getTotalGameFinishedScore();
            long startBackStep = player.getScore().getCounterTotalBackStep();
            long startRoundCounter = game.getRoundCounter();
            long startDummyBackStep = player.getScore().getCounterOfDummyBackMove();

            // Resume sirasinda da YENI checkpoint yazilir (kaldigi yerden "hic durmamis
            // gibi" devam edebilmek icin). Ayni solution_index icin ayni state uretilirse
            // (deterministik algoritma) tam-state UNIQUE constraint bunu sessizce atlar;
            // farkli state uretilirse anomali olarak ayri satir eklenir (bkz.
            // Algo2CheckpointWriter javadoc). Boylece aradaki bosluklar da doldurulur.
            // Artik "bastan calistir" ile AYNI DB kayit modu mekanizmasi: saveMode=yok
            // secilirse resume sirasinda hicbir sey yazilmaz; checkpoint/all secilirse
            // boslukalar doldurulur; flat/trie secilirse bu araliktaki cozumler de
            // ayrica tek tek kaydedilir.
            PlayGame playGame = SolverRunner.play(game, saveMode, checkpointFlag, checkpointVersion, from, to);
            long currentTotalSolved = player.getScore().getTotalGameFinishedScore() - startTotalSolved;
            long currentBackStep = player.getScore().getCounterTotalBackStep() - startBackStep;
            long currentStep = game.getRoundCounter() - startRoundCounter;
            long currentDummyBackStep = player.getScore().getCounterOfDummyBackMove() - startDummyBackStep;
            System.out.println();
            System.out.println("---- Bu oturumda (current session, DB'ye kaydedilmez) ----");
            System.out.println("Current Total Solved     : " + NumberText.of(currentTotalSolved));
            System.out.println("Current Total Step       : " + NumberText.of(currentStep));
            System.out.println("Current Total Back Step  : " + NumberText.of(currentBackStep));
            System.out.println("Current Dummy Back Step  : " + NumberText.of(currentDummyBackStep));

            SolverRunner.appendRunReport(game, "Checkpoint Araligindan Devam", saveMode, playGame);
            return;
        }
    }

    /**
     * Checkpoint'ten devam: hangi checkpoint_version'in kayitlarindan devam edilecek?
     * Surumler aciklama + bu grid'deki satir sayisiyla listelenir; bos girdi =
     * db.properties checkpoint.version. Devamda yazilan yeni checkpoint'ler de secilen
     * surumle yazilir (surumler karismaz). Liste alinamazsa -1.
     */
    private static int selectCheckpointVersion(int row, int col, RunMapType runMapType) {
        List<CheckpointVersionInfo> versions;
        try {
            versions = Algo2ResumeService.versions(row, col, ALGORITHM_ID, runMapType, DbConfig.load());
        } catch (RuntimeException e) {
            System.err.println("[checkpoint][WARN] surumler alinamadi: " + e.getMessage());
            return -1;
        }
        int defaultVersion = Algo2CheckpointConfig.load().checkpointVersion();
        System.out.println("Checkpoint version sec (" + row + "x" + col + "):");
        for (CheckpointVersionInfo v : versions) {
            System.out.println("  " + v.id() + ") " + v.rowCount() + " kayit  - " + v.description());
        }
        while (true) {
            System.out.print("Version (bos = " + defaultVersion + "): ");
            String in = ConsoleInput.readLine().trim();
            if (in.isEmpty()) {
                return defaultVersion;
            }
            try {
                int chosen = Integer.parseInt(in);
                if (versions.stream().anyMatch(v -> v.id() == chosen)) {
                    return chosen;
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("[checkpoint] gecersiz version: '" + in + "'. Tekrar dene.");
        }
    }

    /**
     * Checkpoint listesini "checkpoint no" (solution_index / interval) ile yazdirir -
     * liste SIRASI degil, cunku aradaki bir checkpoint eksikse (bkz. gap doldurma)
     * sira numaralari kayar ve N'in anlami degisir. Checkpoint no ise solution_index'e
     * bagli SABIT bir kimlik: eksik olan numara listede gorunmeyerek bosluk gosterir.
     *
     * {@code missingOnly=false}: TUMU tek tek basilir (eskisi gibi).
     * {@code missingOnly=true}: sadece her GERCEK boslugun iki yanindaki (var olan)
     * sinir checkpoint'leri + ilk/son checkpoint basilir; aralarindaki uzun ardisik
     * (boslugu olmayan) bolgeler "N ara checkpoint gizlendi" diye kisaltilir - binlerce
     * satirlik gecmiste TUM gercek bosluklari tek bakista gormek icin.
     *
     * ONEMLI: Algo2CheckpointWriter, oturum kapanirken interval'e denk gelmese bile
     * SON snapshot'i da yazar (bkz. persistLastIfNeeded) - yani solution_index HER
     * ZAMAN interval'in tam kati olmayabilir (orn. 451760). Boyle bir "ara-durak"
     * satiri no=solution_index/interval hesabinda GERCEK bir checkpoint'in numarasiyla
     * CAKISABILIR (451760/100000=4, tipki 400000/100000=4 gibi) - bu da anlamsiz
     * negatif "eksik" sayilarina yol acar. Bu yuzden ara-durak satirlari (solution_index
     * interval'e tam bolunmeyenler) checkpoint NO SIRALAMASINA hic KATILMAZ; ayri, ozel
     * bir etiketle gosterilir.
     *
     * Bos ise false doner.
     */
    private static boolean printCheckpointList(List<CheckpointSummary> cps, int row, int col, int interval, int checkpointVersion, boolean missingOnly) {
        if (cps.isEmpty()) {
            System.out.println("[checkpoint] " + row + "x" + col + " algo2 checkpoint_version=" + checkpointVersion + " icin kayit yok.");
            return false;
        }
        System.out.println("Checkpoint'ler (" + row + "x" + col + " algo2, checkpoint_version=" + checkpointVersion
                + ", checkpoint no = solution_index/" + interval
                + (missingOnly ? ", SADECE EKSIKLER" : "") + "):");

        List<CheckpointSummary> onGrid = cps.stream()
                .filter(s -> s.solutionIndex() % interval == 0)
                .toList();
        int offGridCount = cps.size() - onGrid.size();

        if (!missingOnly) {
            Long prevNo = null;
            for (CheckpointSummary s : cps) {
                if (s.solutionIndex() % interval != 0) {
                    printAraDurakLine(s);
                    continue;
                }
                long no = s.solutionIndex() / interval;
                if (prevNo != null && no != prevNo + 1) {
                    long missing = no - prevNo - 1;
                    System.out.println("      ... (" + missing + " checkpoint eksik: #" + (prevNo + 1) + "-#" + (no - 1) + ") ...");
                }
                printCheckpointLine(s, interval);
                prevNo = no;
            }
            printElapsedTotal(cps);
            return true;
        }

        if (offGridCount > 0) {
            System.out.println("      (" + offGridCount + " ara-durak checkpoint bu gorunumde gizli - \"Hepsini goster\" ile gorebilirsin)");
        }
        int n = onGrid.size();
        int i = 0;
        while (i < n) {
            int j = i;
            while (j + 1 < n && (onGrid.get(j + 1).solutionIndex() / interval) == (onGrid.get(j).solutionIndex() / interval) + 1) {
                j++;
            }
            // onGrid[i..j] ardisik (bosluksuz) bir blok - sadece basi + (varsa) sonu basilir.
            printCheckpointLine(onGrid.get(i), interval);
            if (j > i) {
                if (j > i + 1) {
                    System.out.println("      (" + (j - i - 1) + " ara checkpoint gizlendi, hepsi ardisik) ");
                }
                printCheckpointLine(onGrid.get(j), interval);
            }
            if (j + 1 < n) {
                long curNo = onGrid.get(j).solutionIndex() / interval;
                long nextNo = onGrid.get(j + 1).solutionIndex() / interval;
                long missing = nextNo - curNo - 1;
                System.out.println("      ... (" + missing + " checkpoint EKSIK: #" + (curNo + 1) + "-#" + (nextNo - 1) + ") ...");
            }
            i = j + 1;
        }
        printElapsedTotal(cps);
        return true;
    }

    private static void printCheckpointLine(CheckpointSummary s, int interval) {
        long no = s.solutionIndex() / interval;
        System.out.printf("  %3d) solution_index=%-10d  round=%-12d  total_solved=%-8d  back=%-10d  dummy=%-9d  elapsed=%-12s  %s%n",
                no, s.solutionIndex(), s.roundCounter(), s.totalSolved(),
                s.totalBackSteps(), s.dummyBackSteps(), formatElapsed(s.elapsedMs()), s.createdAt());
    }

    /** elapsed (ms) → "HH:MM:SS.mmm", gun varsa "Nd HH:MM:SS.mmm"; null (eski satir) → "-". */
    private static String formatElapsed(Long ms) {
        if (ms == null) {
            return "-";
        }
        long d = ms / 86_400_000, h = ms / 3_600_000 % 24, m = ms / 60_000 % 60, sec = ms / 1000 % 60, milli = ms % 1000;
        String hms = String.format("%02d:%02d:%02d.%03d", h, m, sec, milli);
        return d > 0 ? d + "d " + hms : hms;
    }

    /** Listelenen satirlarin elapsed toplami (restart arasi bekleme haric gercek cozme suresi). */
    private static void printElapsedTotal(List<CheckpointSummary> cps) {
        long total = 0;
        int withElapsed = 0;
        for (CheckpointSummary s : cps) {
            if (s.elapsedMs() != null) {
                total += s.elapsedMs();
                withElapsed++;
            }
        }
        if (withElapsed > 0) {
            System.out.println("  Toplam elapsed: " + formatElapsed(total) + "  (" + withElapsed + "/" + cps.size()
                    + " satirda elapsed var; eski satirlar dahil degil)");
        }
    }

    /** Interval'e tam bolunmeyen ("ara-durak"/kapanista yazilmis son snapshot) satir - checkpoint no yok. */
    private static void printAraDurakLine(CheckpointSummary s) {
        System.out.printf("  (ara-durak) solution_index=%-10d  round=%-12d  total_solved=%-8d  back=%-10d  dummy=%-9d  elapsed=%-12s  %s%n",
                s.solutionIndex(), s.roundCounter(), s.totalSolved(),
                s.totalBackSteps(), s.dummyBackSteps(), formatElapsed(s.elapsedMs()), s.createdAt());
    }
}
