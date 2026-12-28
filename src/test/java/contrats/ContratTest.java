package contrats;

import exceptions.ContratInvalideException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de la partie commune à tous les contrats : dates, validité, contrôle de la quantité. */
class ContratTest {

    private static final LocalDate DEBUT = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    /** Sous-classe de test : Contrat est abstraite. La facture vaut la quantité. */
    private static final class ContratDeTest extends Contrat {
        ContratDeTest(LocalDate debut, LocalDate fin) {
            super(debut, fin);
        }

        @Override
        public double calculerFacture(double quantiteKwh, LocalDateTime instant) {
            verifierQuantite(quantiteKwh);
            return quantiteKwh;
        }
    }

    @Test
    @DisplayName("À la création : dates conservées et identifiant propre à chaque contrat")
    void etatInitial() {
        Contrat contrat = new ContratDeTest(DEBUT, FIN);
        assertEquals(DEBUT, contrat.getDateDebut());
        assertEquals(FIN, contrat.getDateFin());
        assertNotEquals(contrat.getId(), new ContratDeTest(DEBUT, FIN).getId());
    }

    @Test
    @DisplayName("Le constructeur refuse une date absente ou une fin avant le début")
    void constructeurRefuseDatesInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new ContratDeTest(null, FIN));
        assertThrows(IllegalArgumentException.class, () -> new ContratDeTest(DEBUT, null));
        assertThrows(IllegalArgumentException.class, () -> new ContratDeTest(FIN, DEBUT));
    }

    @Test
    @DisplayName("Contrat valide du premier au dernier jour inclus, refusé la veille et le lendemain")
    void verifierValidite() {
        Contrat contrat = new ContratDeTest(DEBUT, FIN);
        assertDoesNotThrow(() -> contrat.verifierValidite(DEBUT));
        assertDoesNotThrow(() -> contrat.verifierValidite(FIN));
        assertThrows(ContratInvalideException.class, () -> contrat.verifierValidite(DEBUT.minusDays(1)));

        ContratInvalideException e = assertThrows(ContratInvalideException.class,
                () -> contrat.verifierValidite(FIN.plusDays(1)));
        assertEquals(contrat.getId(), e.getContratId());
        assertEquals(FIN.plusDays(1), e.getDate());
    }

    @Test
    @DisplayName("Une quantité négative est refusée, une quantité nulle est acceptée")
    void controleQuantite() throws ContratInvalideException {
        Contrat contrat = new ContratDeTest(DEBUT, FIN);
        LocalDateTime instant = DEBUT.atTime(12, 0);
        assertThrows(IllegalArgumentException.class, () -> contrat.calculerFacture(-1, instant));
        assertEquals(0.0, contrat.calculerFacture(0, instant), 1e-9);
    }
}
