package simulation;

import contrats.ContratFixe;
import marche.Transaction;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.AlerteReseau;
import reseau.Position;
import reseau.TypeAlerte;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResultatMarcheHoraireTest {

    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 15, 12, 0);

    private MembreCommunaute membre() {
        return new ProsommateurResidentiel(
                new Position(0, 0),
                new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 0.20),
                0, 1);
    }

    @Test
    void copieLesCollectionsEtExposeDesVuesNonModifiables() {
        MembreCommunaute vendeur = membre();
        MembreCommunaute acheteur = membre();
        Transaction transaction = new Transaction(INSTANT, 2, 0.20, vendeur, acheteur);
        AlerteReseau alerte = new AlerteReseau(INSTANT, TypeAlerte.SURCHARGE, 2);
        List<Transaction> transactions = new ArrayList<>(List.of(transaction));
        List<AlerteReseau> alertes = new ArrayList<>(List.of(alerte));
        Map<MembreCommunaute, Double> excedents = new LinkedHashMap<>();
        Map<MembreCommunaute, Double> deficits = new LinkedHashMap<>();
        excedents.put(vendeur, 1.5);
        deficits.put(acheteur, 0.5);
        List<MembreCommunaute> contratsInvalides = new ArrayList<>(List.of(vendeur));

        ResultatMarcheHoraire resultat = new ResultatMarcheHoraire(
                INSTANT, transactions, alertes, excedents, deficits, contratsInvalides);
        transactions.clear();
        alertes.clear();
        excedents.clear();
        deficits.clear();
        contratsInvalides.clear();

        assertEquals(INSTANT, resultat.getInstant());
        assertEquals(List.of(transaction), resultat.getTransactions());
        assertEquals(List.of(alerte), resultat.getAlertes());
        assertEquals(Map.of(vendeur, 1.5), resultat.getExcedentsNonVendus());
        assertEquals(Map.of(acheteur, 0.5), resultat.getDeficitsNonCouverts());
        assertEquals(List.of(vendeur), resultat.getMembresAvecContratExpire());
        assertThrows(UnsupportedOperationException.class,
                () -> resultat.getTransactions().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> resultat.getAlertes().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> resultat.getExcedentsNonVendus().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> resultat.getDeficitsNonCouverts().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> resultat.getMembresAvecContratExpire().clear());
    }

    @Test
    void constructeurSimpleCreeDesCollectionsVides() {
        ResultatMarcheHoraire resultat = new ResultatMarcheHoraire(INSTANT, List.of(), List.of());

        assertTrue(resultat.getTransactions().isEmpty());
        assertTrue(resultat.getAlertes().isEmpty());
        assertTrue(resultat.getExcedentsNonVendus().isEmpty());
        assertTrue(resultat.getDeficitsNonCouverts().isEmpty());
        assertTrue(resultat.getMembresAvecContratExpire().isEmpty());
    }

    @Test
    void refuseLesCollectionsObligatoiresAbsentes() {
        MembreCommunaute membre = membre();
        Map<MembreCommunaute, Double> residu = Map.of(membre, 1.0);
        List<Transaction> transactions = List.of();
        List<AlerteReseau> alertes = List.of();
        List<MembreCommunaute> membres = List.of();

        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(null, transactions, alertes));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(INSTANT, null, alertes));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(INSTANT, transactions, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, null, alertes, residu, residu, membres));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, transactions, null, residu, residu, membres));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, transactions, alertes, null, residu, membres));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, transactions, alertes, residu, null, membres));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, transactions, alertes, residu, residu, null));
    }

    @Test
    void refuseLesEntreesDeResidusInvalides() {
        MembreCommunaute membre = membre();
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, List.of(), List.of(), Map.of(membre, -1.0), Map.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, List.of(), List.of(), Map.of(membre, Double.NaN), Map.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, List.of(), List.of(), Map.of(membre, Double.POSITIVE_INFINITY),
                        Map.of(), List.of()));

        Map<MembreCommunaute, Double> cleNulle = new LinkedHashMap<>();
        cleNulle.put(null, 1.0);
        Map<MembreCommunaute, Double> valeurNulle = new LinkedHashMap<>();
        valeurNulle.put(membre, null);
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, List.of(), List.of(), cleNulle, Map.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new ResultatMarcheHoraire(
                        INSTANT, List.of(), List.of(), Map.of(), valeurNulle, List.of()));
    }
}
