package validation;

import errormessage.InvalidGameConfigException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SquareValidationGameTest {

    @Test
    void mapMustBeAtLeast5x5() {
        assertDoesNotThrow(() -> new SquareValidationGame(5, 5));
        assertDoesNotThrow(() -> new SquareValidationGame(5, 100));
        assertThrows(InvalidGameConfigException.class, () -> new SquareValidationGame(4, 5));
        assertThrows(InvalidGameConfigException.class, () -> new SquareValidationGame(5, 4));
    }
}
