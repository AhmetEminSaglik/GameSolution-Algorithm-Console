package game.play.report;

import game.RunMapType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SquareTotalsFileTest {

    @TempDir
    Path dir;

    private SquareTotalsFile run(Path file, String title) {
        return new SquareTotalsFile(List.of(file), () -> title);
    }

    private static List<String> lines(Path file) throws IOException {
        return Files.readAllLines(file).stream().map(l -> l.replaceAll(" \\| \\d{4}-.*", "")).filter(l -> !l.isEmpty()).toList();
    }

    @Test
    void yeniKosuEnUsteGelirVeEskiIcerikKorunur() throws IOException {
        Path file = dir.resolve("a.txt");
        Files.writeString(file, "[0][0] = 552\n");
        SquareTotalsFile run = run(file, "yeni");
        run.append("[0][0] = 1\n");
        run.append("[1][0] = 2\n");
        assertEquals(List.of("yeni", "[0][0] = 1", "[1][0] = 2", SquareTotalsFile.SEPARATOR, "[0][0] = 552"), lines(file));
    }

    @Test
    void bosDosyadaAyracOlmaz() throws IOException {
        Path file = dir.resolve("a.txt");
        run(file, "ilk").append("[0][0] = 1\n");
        assertEquals(List.of("ilk", "[0][0] = 1"), lines(file));
    }

    @Test
    void ayniAndaCalisanIkiKosuBirbiriniEzmez() throws IOException {
        Path file = dir.resolve("a.txt");
        SquareTotalsFile first = run(file, "bir");
        SquareTotalsFile second = run(file, "iki");
        first.append("[0][0] = 1\n");
        second.append("[0][0] = 5\n");
        first.append("[1][0] = 2\n");
        assertEquals(List.of("iki", "[0][0] = 5", SquareTotalsFile.SEPARATOR, "bir", "[0][0] = 1", "[1][0] = 2"), lines(file));
    }

    @Test
    void yazilamayanSatirSonrakiYazistaTamamlanir() throws IOException {
        Path file = dir.resolve("a.txt");
        Files.createDirectory(file);
        SquareTotalsFile run = run(file, "bir");
        run.append("[0][0] = 1\n");
        Files.delete(file);
        run.append("[1][0] = 2\n");
        assertEquals(List.of("bir", "[0][0] = 1", "[1][0] = 2"), lines(file));
    }

    @Test
    void ozetUniqueteTumTahtayiDaYazar() {
        assertTrue(SquareTotalsFile.summary(RunMapType.UNIQUE, 2816, 12400, "0:0:0:1").contains("12_400"));
    }
}
