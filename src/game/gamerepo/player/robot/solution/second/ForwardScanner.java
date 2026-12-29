package game.gamerepo.player.robot.solution.second;

import game.gamerepo.Model;
import game.gamerepo.player.Player;
import game.location.Direction;

/**
 * Gidilebilecek kareleri tarar ve en az cikisi olani secer (dar geciti once tuket).
 * Tek nesne butun kosu boyunca kullanilir; sonuc alanlarda durur, her turda nesne uretilmez.
 */
final class ForwardScanner {

    /** Bu kadar tek girisli kare gorulunce taramaya devam etmek anlamsiz, geri donulur. */
    private static final int ONE_WAY_LIMIT = 3;

    private Direction selected;
    private int oneWayCount;
    private Direction forced;

    void scan(Player player, Model model, boolean exitLocated) {
        selected = Direction.BACK;
        oneWayCount = 0;
        forced = null;
        int fewestWays = Integer.MAX_VALUE;
        boolean lastMove = player.getStep() == model.getTotalSquareCount() - 1;
        int x = player.getLocation().getX();
        int y = player.getLocation().getY();

        for (Direction direction : Direction.FORWARD) {
            if (!player.canGo(direction)) {
                continue;
            }
            int ways = countWays(model, x + direction.dx, y + direction.dy);
            if (ways == 0 && !lastMove) {
                selected = Direction.BACK;
                return;
            }
            if (ways < fewestWays) {
                fewestWays = ways;
                selected = direction;
            }
            if (ways == 1) {
                oneWayCount++;
                if (exitLocated) {
                    forced = Direction.BACK;
                }
                if (oneWayCount == 2) {
                    forced = direction;
                }
                if (oneWayCount == ONE_WAY_LIMIT) {
                    selected = Direction.BACK;
                    return;
                }
            }
        }
    }

    private static int countWays(Model model, int x, int y) {
        int ways = 0;
        for (Direction direction : Direction.FORWARD) {
            if (model.isFree(x + direction.dx, y + direction.dy)) {
                ways++;
            }
        }
        return ways;
    }

    /** Gidilecek yon; ilerlenemiyorsa BACK. */
    Direction selected() {
        return selected;
    }

    /** Tek cikisi kalan komsu sayisi (kuraldaki O). */
    int oneWayCount() {
        return oneWayCount;
    }

    /** Bu kareye geri donuldugunde secilecek yon; serbestse null. */
    Direction forced() {
        return forced;
    }
}
