package game.gamerepo.player.robot;

/** Kosunun baslangicindan beri gecen sure. */
public class TimeKeeper {

    private final long start = System.nanoTime();

    /** "saat:dakika:saniye:milisaniye" */
    public String getElapsedText() {
        return format(System.nanoTime() - start);
    }

    public static String format(long nanos) {
        long ms = nanos / 1_000_000;
        return ms / 3_600_000 + ":" + ms / 60_000 % 60 + ":" + ms / 1000 % 60 + ":" + ms % 1000;
    }
}
