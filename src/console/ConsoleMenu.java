package console;

import errormessage.InvalidGameConfigException;
import game.Game;
import game.RunMapType;
import persistence.DbSaveMode;
import utility.ConsoleInput;

/** Sorulan sorular. Her metot tek soru sorar ve cevabini dondurur. */
final class ConsoleMenu {

    enum Algorithm { FIRST, SECOND, SECOND_FAST, THIRD, THIRD_FAST, THIRD_GROUPS }

    private ConsoleMenu() {
    }

    /** "5" → 5x5, "5 6" ya da "5x6" → 5 satir 6 sutun. Gecersiz girdide tekrar sorar. */
    static Game askGame() {
        while (true) {
            System.out.print("Grid boyutu (kare icin tek sayi, dikdortgen icin \"satir sutun\" ya da \"5x6\"): ");
            String line = ConsoleInput.readLine().trim().toLowerCase();
            String[] parts = line.split("[\\sx]+");
            try {
                int rows = Integer.parseInt(parts[0]);
                return new Game(rows, parts.length > 1 ? Integer.parseInt(parts[1]) : rows);
            } catch (NumberFormatException e) {
                System.out.println("[hata] gecersiz grid boyutu: '" + line + "'. Tekrar dene.");
            } catch (InvalidGameConfigException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    static boolean askIsPerson() {
        while (true) {
            System.out.println("Select Player : \nPerson : 1 \n Robot : 2");
            switch (ConsoleInput.readLine().trim()) {
                case "1": return true;
                case "2": return false;
                default: System.out.println("Unknown choice");
            }
        }
    }

    static Algorithm askAlgorithm() {
        System.out.println("Please select the solution algorithm : "
                + "\n1-) First Solution : Combination"
                + "\n2-) Second Solution : Calculate Forward Ways"
                + "\n2h-) Second Solution (hizli) : ayni kural, bitboard - sadece sayar, DB kaydi yok"
                + "\n3-) Third Solution : komsu sayisi - sadece sayar, DB kaydi yok"
                + "\n3h-) Third Solution (hizli) : daha az cikmaz sokak - sadece sayar, DB kaydi yok"
                + "\n3m-) Third Solution + grup ve mavi kare kurallari : daha az hamle, daha uzun sure");
        return switch (ConsoleInput.readLine().trim().toLowerCase()) {
            case "1" -> Algorithm.FIRST;
            case "2h" -> Algorithm.SECOND_FAST;
            case "3" -> Algorithm.THIRD;
            case "3h" -> Algorithm.THIRD_FAST;
            case "3m" -> Algorithm.THIRD_GROUPS;
            default -> Algorithm.SECOND;
        };
    }

    static boolean askResumeFromCheckpoint() {
        System.out.println("Baslangic:  1) Bastan calistir   2) Checkpoint araligindan cozum goster");
        return ConsoleInput.readLine().trim().equals("2");
    }

    static DbSaveMode askSaveMode() {
        System.out.println("DB kayit modu sec:  0) yok   1) flat   2) trie   3) checkpoint   4) all");
        return switch (ConsoleInput.readLine().trim()) {
            case "1" -> DbSaveMode.FLAT;
            case "2" -> DbSaveMode.TRIE;
            case "3" -> DbSaveMode.CHECKPOINT;
            case "4" -> DbSaveMode.ALL;
            default -> DbSaveMode.NONE;
        };
    }

    static RunMapType askRunMapType() {
        System.out.println("Tarama sec:  1) ALL (tum kareler)   2) UNIQUE (sadece simetri temel bolgesi)   (bos = 2)");
        RunMapType type = RunMapType.parse(ConsoleInput.readLine());
        return type == null ? RunMapType.UNIQUE : type;
    }
}
