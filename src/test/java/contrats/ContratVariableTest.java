package contrats;

import exceptions.ContratInvalideException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests de {@link ContratVariable} : prix de base × facteur horaire × indice de marché.
 * Contrat de test : 0,20 €/kWh. Toutes les factures portent sur 10 kWh, soit 2 € hors
 * pointe et hors nuit.
 */
class ContratVariableTest {

    private static final double DELTA = 1e-9;
    private static final LocalDate DEBUT = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    private final ContratVariable contrat = new ContratVariable(DEBUT, FIN, 0.20);

    private double factureA(int heure, int minute) throws ContratInvalideException {
        return contrat.calculerFacture(10, LocalDateTime.of(2026, 6, 15, heure, minute));
    }

    @Test
    @DisplayName("À la création : prix de base conservé et indice neutre")
    void etatInitial() {
        assertEquals(0.20, contrat.getPrixBase(), DELTA);
        assertEquals(1.0, contrat.getIndiceMarche(), DELTA);
    }

    @Test
    @DisplayName("Nuit, de 0 h à 6 h exclue : -20 %")
    void factureNuit() throws ContratInvalideException {
        assertEquals(1.6, factureA(0, 0), DELTA);
        assertEquals(1.6, factureA(5, 59), DELTA);
        assertEquals(2.0, factureA(6, 0), DELTA);
    }

    @Test
    @DisplayName("Pointe du soir, de 18 h à 21 h exclue : +30 %")
    void facturePointe() throws ContratInvalideException {
        assertEquals(2.0, factureA(17, 59), DELTA);
        assertEquals(2.6, factureA(18, 0), DELTA);
        assertEquals(2.6, factureA(20, 59), DELTA);
        assertEquals(2.0, factureA(21, 0), DELTA);
    }

    @Test
    @DisplayName("L'indice de marché multiplie la facture et se combine au facteur horaire")
    void factureAvecIndice() throws ContratInvalideException {
        contrat.setIndiceMarche(1.5);
        assertEquals(3.0, factureA(12, 0), DELTA);  // 2 × 1,5
        assertEquals(3.9, factureA(19, 0), DELTA);  // 2 × 1,3 × 1,5
    }

    @Test
    @DisplayName("Un indice nul ou négatif est refusé et l'ancien indice est conservé")
    void indiceInvalideRefuse() {
        assertThrows(IllegalArgumentException.class, () -> contrat.setIndiceMarche(0));
        assertThrows(IllegalArgumentException.class, () -> contrat.setIndiceMarche(-1));
        assertEquals(1.0, contrat.getIndiceMarche(), DELTA);
    }

    @Test
    @DisplayName("Contrat expiré, quantité négative ou prix de base négatif : refusés")
    void casRefuses() {
        assertThrows(ContratInvalideException.class,
                () -> contrat.calculerFacture(10, LocalDateTime.of(2027, 1, 1, 0, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> contrat.calculerFacture(-1, LocalDateTime.of(2026, 6, 15, 12, 0)));
        assertThrows(IllegalArgumentException.class, () -> new ContratVariable(DEBUT, FIN, -0.01));
    }
}
