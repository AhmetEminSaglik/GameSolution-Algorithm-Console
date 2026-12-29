package game.gamerepo.player.robot.solution.second;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeadEndRuleTest {

    /** Dogruluk tablosu: detayli-cozum-2.md, Bolum 7. */
    @Test
    void atMostTwoOneWaySquares() {
        boolean[] exitFree = {false, false, false, true};
        boolean[] exitLocated = {false, false, true, true};
        for (int oneWay = 0; oneWay <= 3; oneWay++) {
            assertEquals(exitFree[oneWay], DeadEndRule.isDeadEnd(false, oneWay), "bitis yok, O=" + oneWay);
            assertEquals(exitLocated[oneWay], DeadEndRule.isDeadEnd(true, oneWay), "bitis var, O=" + oneWay);
        }
    }
}
