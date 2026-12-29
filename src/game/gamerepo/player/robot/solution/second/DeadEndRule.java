package game.gamerepo.player.robot.solution.second;

/**
 * Cikmaz sokak kurali: {@code E + O <= 2}.
 *
 * <p>Tek girisi kalan bir kare ya yolun bitisidir ya da hemen simdi girilmelidir.
 * E = daha once bulunmus bitis karesi (0 ya da 1), O = su anki karenin tek girisli komsulari.
 * Biri bitis, biri siradaki hamle olabilir; ucuncusune yer kalmaz.
 */
final class DeadEndRule {

    private static final int MAX_ONE_WAY_SQUARES = 2;

    private DeadEndRule() {
    }

    static boolean isDeadEnd(boolean exitLocated, int oneWayCount) {
        return (exitLocated ? 1 : 0) + oneWayCount > MAX_ONE_WAY_SQUARES;
    }
}
