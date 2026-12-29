package game.play.report;

import game.RunMapType;
import print.NumberText;
import print.PrintAble;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Supplier;

/**
 * Kare kare cozum sayilari: {@code [0][0] = 302_282}. Her kosu kendi blogunu dosyanin EN USTUNE acar,
 * kareler bittikce bloguna satir ekler; bloklarin arasinda {@link #SEPARATOR} durur.
 *
 * <p>Ayni blok iki dosyaya yazilir: algoritmanin kendi dosyasi ve o boyuttaki tum algoritmalarin ortak dosyasi.
 * Dosyaya yazilamazsa (orn. baska program kilitledi) uzun kosu durmaz; sonraki yazista blok tamamlanir.
 */
public final class SquareTotalsFile implements PrintAble {

    static final String SEPARATOR = "========================================";
    private static final Path FOLDER = Path.of("rapor", "FileTotalScoreCount");
    private static final String SUFFIX = "_EverySingleSquareTotalValue.txt";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final List<Target> targets;
    private final Supplier<String> title;
    private String block = "";

    /** {@code title}: ilk satir yazilirken okunur, tarama tipi o an bellidir. */
    SquareTotalsFile(List<Path> files, Supplier<String> title) {
        this.targets = files.stream().map(Target::new).toList();
        this.title = title;
    }

    /** {@code algorithm}: "1", "2", "2h", "3", "3h", "3m". {@code scan}: tarama tipi ve varsa not. */
    public static SquareTotalsFile of(String algorithm, String mapName, Supplier<String> scan) {
        return new SquareTotalsFile(
                List.of(FOLDER.resolve("Solution-" + algorithm + "-" + mapName + SUFFIX),
                        FOLDER.resolve("TumAlgoritmalar-" + mapName + SUFFIX)),
                () -> mapName + " | " + label(algorithm)
                        + " | " + scan.get());
    }

    private static String label(String algorithm) {
        return switch (algorithm) {
            case "2h" -> "2h (hizli 2. algoritma)";
            case "3h" -> "3h (hizli 3. algoritma)";
            case "3m" -> "3m (3. algoritma + grup ve mavi)";
            default -> algorithm + ". algoritma";
        };
    }

    /** Satirin sonundaki kareden sonra bos satir birakilir. */
    public static String line(int x, int y, int rowCount, long solutions) {
        return "[" + x + "][" + y + "] = " + NumberText.of(solutions) + "\n" + (x == rowCount - 1 ? "\n" : "");
    }

    public static String summary(RunMapType runMapType, long total, long wholeBoardTotal, String elapsed) {
        String text = "Toplam = " + NumberText.of(total);
        if (runMapType == RunMapType.UNIQUE) {
            text += " | Tum tahta (carpanlarla) = " + NumberText.of(wholeBoardTotal);
        }
        return text + " | Sure = " + elapsed + "\n";
    }

    @Override
    public void append(String text) {
        if (block.isEmpty()) {
            block = title.get() + " | " + LocalDateTime.now().format(TIME) + "\n\n";
        }
        block += text;
        targets.forEach(target -> target.save(block));
    }

    @Override
    public void write(String text) {
        append(text);
    }

    private static final class Target {
        private final Path file;
        /** Blogun dosyada duran son hali; ayni anda calisan baska kosunun blogu ezilmesin diye yeri bununla bulunur. */
        private String written = "";

        Target(Path file) {
            this.file = file;
        }

        void save(String block) {
            try {
                Files.createDirectories(file.toAbsolutePath().getParent());
                String current = Files.exists(file) ? Files.readString(file) : "";
                int at = written.isEmpty() ? -1 : current.indexOf(written);
                String updated;
                if (at >= 0) {
                    updated = current.substring(0, at) + block + current.substring(at + written.length());
                } else {
                    updated = current.isBlank() ? block : block + SEPARATOR + "\n" + current;
                }
                Files.writeString(file, updated);
                written = block;
            } catch (IOException e) {
                System.err.println("[UYARI] " + file + " yazilamadi: " + e.getMessage());
            }
        }
    }
}
