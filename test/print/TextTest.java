package print;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextTest {

    @Test
    void numbersAreGroupedInThrees() {
        assertEquals("0", NumberText.of(0));
        assertEquals("999", NumberText.of(999));
        assertEquals("1_000", NumberText.of(1_000));
        assertEquals("1_234_567", NumberText.of(1_234_567));
    }

    /** 2 x 3 tahta: x saga, y yukari. */
    @Test
    void boardIsDrawnWithNorthUp() {
        int[][] board = {{1, 0, 12}, {0, 2, 0}};
        assertEquals("|12 ||   |\n|   || 2 |\n| 1 ||   |\n", BoardText.of(board));
    }
}
