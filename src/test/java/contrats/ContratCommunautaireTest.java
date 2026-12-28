package contrats;

import exceptions.ContratInvalideException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de {@link ContratCommunautaire} : tarif préférentiel entre membres. */
class ContratCommunautaireTest {

    private static final double DELTA = 1e-9;
    private static final LocalDate DEBUT = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    private final ContratCommunautaire contrat = new ContratCommunautaire(DEBUT, FIN, 0.12);

    @Test
    @DisplayName("Facture = quantité × tarif")
    void facture() throws ContratInvalideException {
        assertEquals(0.12, contrat.getTarifPreferentiel(), DELTA);
        // 10 kWh × 0.12 €/kWh
        assertEquals(1.2, contrat.calculerFacture(10, LocalDateTime.of(2026, 6, 15, 12, 0)), DELTA);
    }

    @Test
    @DisplayName("Contrat facturable jusqu'à la dernière minute du jour de fin, refusé ensuite")
    void factureRefuseeApresExpiration() throws ContratInvalideException {
        assertEquals(1.2, contrat.calculerFacture(10, LocalDateTime.of(2026, 12, 31, 23, 59)), DELTA);
        assertThrows(ContratInvalideException.class,
                () -> contrat.calculerFacture(10, LocalDateTime.of(2027, 1, 1, 0, 0)));
    }

    @Test
    @DisplayName("Quantité négative et tarif négatif refusés, tarif nul accepté")
    void valeursNegativesRefusees() {
        assertThrows(IllegalArgumentException.class,
                () -> contrat.calculerFacture(-1, LocalDateTime.of(2026, 6, 15, 12, 0)));
        assertThrows(IllegalArgumentException.class, () -> new ContratCommunautaire(DEBUT, FIN, -0.01));
        assertEquals(0.0, new ContratCommunautaire(DEBUT, FIN, 0).getTarifPreferentiel(), DELTA);
    }
}
