package print;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * rapor/<klasor>/<ad>.txt dosyasina yazar. Ciktilar proje kokune degil buraya toplanir;
 * alt klasor cikti turunu ayirir (orn. "FileScore", "RunStatistic").
 */
public class FileWriteProcess implements PrintAble {

    private static final String REPORT_ROOT = "rapor";

    private final Path file;

    public FileWriteProcess(String folder, String name) {
        file = Path.of(REPORT_ROOT, folder, name + ".txt");
    }

    @Override
    public void write(String text) {
        save(text, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    @Override
    public void append(String text) {
        save(text, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private void save(String text, StandardOpenOption... options) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, options);
        } catch (IOException e) {
            throw new UncheckedIOException(file + " yazilamadi", e);
        }
    }
}
