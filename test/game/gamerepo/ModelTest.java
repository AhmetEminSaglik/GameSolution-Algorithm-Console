package game.gamerepo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModelTest {

    @Test
    void totalSquareCount_isEdgeSquared() {
        Model model = new Model(5, 5);
        assertEquals(25, model.getTotalSquareCount());
        assertEquals(36, new Model(6, 6).getTotalSquareCount());
    }

    @Test
    void gameMapAreaName_isEdgeXEdge() {
        Model model = new Model(7, 7);
        assertEquals("7x7", model.getGameMapAreaName());
    }
}
