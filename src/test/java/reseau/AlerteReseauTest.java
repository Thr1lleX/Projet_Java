package reseau;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de {@link AlerteReseau}. */
class AlerteReseauTest {

    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 15, 19, 0);

    @Test
    @DisplayName("Instant ou type absent : refusé")
    void parametresObligatoires() {
        assertThrows(IllegalArgumentException.class, () -> new AlerteReseau(null, TypeAlerte.SURCHARGE, 1));
        assertThrows(IllegalArgumentException.class, () -> new AlerteReseau(INSTANT, null, 1));
    }
}
