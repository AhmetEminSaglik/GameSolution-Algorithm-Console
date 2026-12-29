package Main;

import batch.BatchMain;
import console.GameConsole;

public class Main {

    /** Her kosu bitince en bastan sorar; onceki kosudan hicbir state kalmaz. Girdi bitince (EOF) cikar. */
    public static void main(String[] args) {
        configureLogging();
        if (BatchMain.isRequested(args)) {
            System.exit(BatchMain.run(args));
        }
        while (true) {
            try {
                GameConsole.runOnce(args);
            } catch (java.util.NoSuchElementException eof) {
                System.out.println("Girdi kalmadi, cikiliyor.");
                break;
            }
            System.out.println();
            System.out.println("==================== YENI CALISMA ====================");
        }
    }

    /**
     * slf4j-simple'in konsol formatini ayarlar (zaman damgasi + kisa class adi + seviye).
     * Herhangi bir Logger ilk kez alinmadan ONCE calismali (SimpleLogger ayarlari lazy
     * okur) - main()'in ilk satiri olmasi bunu garantiler.
     */
    private static void configureLogging() {
        System.setProperty("org.slf4j.simpleLogger.showDateTime", "true");
        System.setProperty("org.slf4j.simpleLogger.dateTimeFormat", "yyyy-MM-dd HH:mm:ss.SSS");
        System.setProperty("org.slf4j.simpleLogger.showShortLogName", "true");
        System.setProperty("org.slf4j.simpleLogger.levelInBrackets", "true");
        System.setProperty("org.slf4j.simpleLogger.defaultLogLevel", "info");
        // HikariCP kendi ic havuz loglarini (Starting/Added connection/Shutdown...) INFO
        // seviyesinde basar - bunlar zararsiz ama gurultu. Sadece bunlari sustur, bizim
        // kendi loglarimiz (persistence.checkpoint.*) defaultLogLevel=info'da kalsin.
        System.setProperty("org.slf4j.simpleLogger.log.com.zaxxer.hikari", "warn");
    }
}
