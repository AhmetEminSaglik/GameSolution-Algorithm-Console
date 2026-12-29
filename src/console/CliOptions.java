package console;

import game.RunMapType;
import persistence.DbConfig;
import persistence.DbSaveMode;

/**
 * Komut satiri secenekleri; {@code null} = verilmedi, menude sorulur.
 *   --save=none|flat|trie|checkpoint|both|all   (--save-db = flat)
 *   --map=all|unique
 *   --checkpoint
 * Kayit modu verilmisse (ya da PATHEXPLORER_DB_ENABLED=1) kosu sessizdir: tarama da sorulmaz, UNIQUE olur.
 */
record CliOptions(DbSaveMode saveMode, RunMapType runMapType, boolean checkpoint) {

    static CliOptions parse(String[] args) {
        DbSaveMode saveMode = DbConfig.isDbEnabled() ? DbSaveMode.FLAT : null;
        RunMapType runMapType = null;
        boolean checkpoint = false;
        for (String arg : args) {
            if (arg.equals("--save-db")) {
                saveMode = DbSaveMode.FLAT;
            } else if (arg.startsWith("--save=")) {
                saveMode = DbSaveMode.fromArg(arg.substring("--save=".length()));
            } else if (arg.startsWith("--map=")) {
                RunMapType parsed = RunMapType.parse(arg.substring("--map=".length()));
                runMapType = parsed == null ? RunMapType.UNIQUE : parsed;
            } else if (arg.equals("--checkpoint")) {
                checkpoint = true;
            }
        }
        if (saveMode != null && runMapType == null) {
            runMapType = RunMapType.UNIQUE;
        }
        return new CliOptions(saveMode, runMapType, checkpoint);
    }
}
