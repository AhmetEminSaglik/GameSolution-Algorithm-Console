package game.location;

import game.Game;
import game.RunMapType;
import org.junit.jupiter.api.Test;
import support.GameHarness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DirectionTest {

    /** Siradaki yon numaralari checkpoint'te ve trie'de sakli; degisirse eski kayitlar bozulur. */
    @Test
    void orderIsFixedBecauseItIsStoredInTheDatabase() {
        int[][] expected = {{0, 3}, {2, 2}, {3, 0}, {2, -2}, {0, -3}, {-2, -2}, {-3, 0}, {-2, 2}};
        for (int i = 0; i < expected.length; i++) {
            assertEquals(i, Direction.FORWARD[i].ordinal());
            assertEquals(expected[i][0], Direction.FORWARD[i].dx);
            assertEquals(expected[i][1], Direction.FORWARD[i].dy);
        }
        assertEquals(8, Direction.BACK.ordinal());
        assertEquals(Direction.COUNT, Direction.values().length);
    }

    @Test
    void keysMatchTheNumericKeypad() {
        assertEquals(Direction.NORTH, Direction.fromKey(8));
        assertEquals(Direction.EAST, Direction.fromKey(6));
        assertEquals(Direction.SOUTH_WEST, Direction.fromKey(1));
        assertEquals(Direction.BACK, Direction.fromKey(5));
        assertNull(Direction.fromKey(0));
    }

    @Test
    void isFree_checksBordersAndVisitedSquares() {
        Game game = GameHarness.robotGame(5, 6, GameHarness.FIRST_SOLUTION, RunMapType.ALL);
        assertTrue(game.getModel().isFree(4, 5));
        assertFalse(game.getModel().isFree(5, 0));
        assertFalse(game.getModel().isFree(0, 6));
        assertFalse(game.getModel().isFree(-1, 0));
        assertFalse(game.getModel().isFree(0, -1));
        game.getModel().getVisitedAreas()[2][2] = true;
        assertFalse(game.getModel().isFree(2, 2));
    }
}
