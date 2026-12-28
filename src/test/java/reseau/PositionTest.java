package reseau;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de {@link Position} : coordonnées et distance euclidienne, en km. */
class PositionTest {

    private static final double DELTA = 1e-9;

    @Test
    @DisplayName("Distance euclidienne, identique dans les deux sens (triangle 3-4-5) ; position absente refusée")
    void distance() {
        Position a = new Position(1, 1);
        Position b = new Position(4, 5);
        assertEquals(5.0, a.calculerDistance(b), DELTA);
        assertEquals(5.0, b.calculerDistance(a), DELTA);
        assertEquals(0.0, a.calculerDistance(new Position(1, 1)), DELTA);
        assertThrows(IllegalArgumentException.class, () -> new Position(0, 0).calculerDistance(null));
    }
}
