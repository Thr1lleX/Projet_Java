package contrats;

import exceptions.ContratInvalideException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de {@link ContratFixe} : prix unitaire constant. */
class ContratFixeTest {

    private static final double DELTA = 1e-9;
    private static final LocalDate DEBUT = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    private final ContratFixe contrat = new ContratFixe(DEBUT, FIN, 0.20);

    @Test
    @DisplayName("Facture = quantité × tarif")
    void facture() throws ContratInvalideException {
        assertEquals(0.20, contrat.getPrixUnitaireFixe(), DELTA);
        // 10 kWh × 0.20 €/kWh
        assertEquals(2.0, contrat.calculerFacture(10, LocalDateTime.of(2026, 6, 15, 12, 0)), DELTA);
    }

    @Test
    @DisplayName("Contrat facturable jusqu'à la dernière minute du jour de fin, refusé ensuite")
    void factureRefuseeApresExpiration() throws ContratInvalideException {
        assertEquals(2.0, contrat.calculerFacture(10, LocalDateTime.of(2026, 12, 31, 23, 59)), DELTA);
        assertThrows(ContratInvalideException.class,
                () -> contrat.calculerFacture(10, LocalDateTime.of(2027, 1, 1, 0, 0)));
    }

    @Test
    @DisplayName("Quantité négative et tarif négatif refusés, tarif nul accepté")
    void valeursNegativesRefusees() {
        assertThrows(IllegalArgumentException.class,
                () -> contrat.calculerFacture(-1, LocalDateTime.of(2026, 6, 15, 12, 0)));
        assertThrows(IllegalArgumentException.class, () -> new ContratFixe(DEBUT, FIN, -0.01));
        assertEquals(0.0, new ContratFixe(DEBUT, FIN, 0).getPrixUnitaireFixe(), DELTA);
    }
}
