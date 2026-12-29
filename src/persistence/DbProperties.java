package persistence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** db.properties'i okur: once classpath, orada yoksa calisma dizini. */
public final class DbProperties {

    private static final String FILE_NAME = "db.properties";

    private DbProperties() {
    }

    /** Dosya yoksa ya da okunamazsa bos doner (okunamadiysa uyari basar), varsayilanlar kullanilir. */
    public static Properties load() {
        Properties properties = new Properties();
        try (InputStream in = open()) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[UYARI] " + FILE_NAME + " okunamadi, varsayilan ayarlar kullanilacak: " + e.getMessage());
        }
        return properties;
    }

    private static InputStream open() throws IOException {
        InputStream in = DbProperties.class.getResourceAsStream("/" + FILE_NAME);
        Path file = Path.of(FILE_NAME);
        return in == null && Files.exists(file) ? Files.newInputStream(file) : in;
    }
}
