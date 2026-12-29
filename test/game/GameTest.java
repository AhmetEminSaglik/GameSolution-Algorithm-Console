package game;

import errormessage.InvalidGameConfigException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameTest {

    @Test
    void mapMustBeAtLeast5x5() {
        assertDoesNotThrow(() -> new Game(5, 5));
        assertDoesNotThrow(() -> new Game(5, 100));
        assertThrows(InvalidGameConfigException.class, () -> new Game(4, 5));
        assertThrows(InvalidGameConfigException.class, () -> new Game(5, 4));
    }
}
