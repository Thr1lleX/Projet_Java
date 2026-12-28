package simulation;

import contrats.ContratFixe;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.Position;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BilanHoraireTest {

    private MembreCommunaute membre() {
        return new ProsommateurResidentiel(
                new Position(0, 0),
                new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 0.2),
                0,
                1);
    }

    @Test
    void conserveInstantEtBilanSansExposerUneMapModifiable() {
        LocalDateTime instant = LocalDateTime.of(2026, 6, 15, 12, 0);
        MembreCommunaute membre = membre();
        Map<MembreCommunaute, BilanMembre> source = new LinkedHashMap<>();
        source.put(membre, new BilanMembre(5, 3, 1, 0, 1));

        BilanHoraire bilan = new BilanHoraire(instant, source);
        source.clear();

        assertEquals(instant, bilan.getInstant());
        assertEquals(new BilanMembre(5, 3, 1, 0, 1), bilan.getBilansParMembre().get(membre));
        assertThrows(UnsupportedOperationException.class,
                () -> bilan.getBilansParMembre().clear());
    }

    @Test
    void accepteUnBilanVideEtUnBilanRestantNegatif() {
        assertTrue(new BilanHoraire(LocalDateTime.now(), Map.of())
                .getBilansParMembre().isEmpty());
        assertEquals(-2, new BilanMembre(1, 4, 0, 1, -2).bilanRestant(), 1e-9);
    }

    @Test
    void refuseLesDonneesEnergetiquesInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new BilanMembre(-1, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new BilanMembre(0, Double.NaN, 0, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new BilanMembre(0, 0, 0, 0, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,
                () -> new BilanHoraire(null, Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new BilanHoraire(LocalDateTime.now(), null));
    }

    @Test
    void resultatMarcheCopieLesListesEtLesRendNonModifiables() {
        LocalDateTime instant = LocalDateTime.of(2026, 6, 15, 12, 0);
        var transactions = new java.util.ArrayList<marche.Transaction>();
        var alertes = new java.util.ArrayList<reseau.AlerteReseau>();
        ResultatMarcheHoraire resultat = new ResultatMarcheHoraire(instant, transactions, alertes);
        transactions.add(null);
        alertes.add(null);

        assertEquals(instant, resultat.getInstant());
        assertTrue(resultat.getTransactions().isEmpty());
        assertTrue(resultat.getAlertes().isEmpty());
        assertThrows(UnsupportedOperationException.class,
                () -> resultat.getTransactions().add(null));
        assertThrows(UnsupportedOperationException.class,
                () -> resultat.getAlertes().add(null));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(instant, null, List.of()));
    }
}
