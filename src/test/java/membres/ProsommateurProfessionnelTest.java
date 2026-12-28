package membres;

import commun.JeuDeTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.Position;

import java.util.List;

import static commun.JeuDeTest.DELTA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de {@link ProsommateurProfessionnel} : découvert de 5 000 €, volume minimum et contraintes. */
class ProsommateurProfessionnelTest {

    private static ProsommateurProfessionnel entreprise(double solde, double volumeMin) {
        return new ProsommateurProfessionnel(new Position(0, 0), JeuDeTest.contratValide(), solde, volumeMin);
    }

    @Test
    @DisplayName("Découvert autorisé jusqu'à -5 000 €")
    void decouvert() {
        assertEquals(-5000.0, entreprise(-5000, 0).getSeuilDecouvert(), DELTA);
        assertThrows(IllegalArgumentException.class, () -> entreprise(-5000.01, 0));
    }

    @Test
    @DisplayName("Le volume minimum est modifiable, mais jamais négatif")
    void volumeMinimum() {
        ProsommateurProfessionnel entreprise = entreprise(0, 100);
        assertEquals(100.0, entreprise.getVolumeContractuelMin(), DELTA);
        entreprise.setVolumeContractuelMin(0);
        assertEquals(0.0, entreprise.getVolumeContractuelMin(), DELTA);
        assertThrows(IllegalArgumentException.class, () -> entreprise.setVolumeContractuelMin(-1));
        assertThrows(IllegalArgumentException.class, () -> entreprise(0, -1));
    }

    @Test
    @DisplayName("Le volume minimum est respecté dès qu'il est exactement atteint")
    void respectDuVolume() {
        ProsommateurProfessionnel entreprise = entreprise(0, 100);
        assertFalse(entreprise.respecteVolumeMin(99.9));
        assertTrue(entreprise.respecteVolumeMin(100));
        assertTrue(entreprise.respecteVolumeMin(150));
    }

    @Test
    @DisplayName("Les contraintes s'ajoutent dans l'ordre ; une contrainte vide est refusée")
    void contraintes() {
        ProsommateurProfessionnel entreprise = entreprise(0, 0);
        entreprise.ajouterContrainte("Pas de coupure entre 8 h et 18 h");
        entreprise.ajouterContrainte("Puissance souscrite de 36 kVA");
        assertEquals(List.of("Pas de coupure entre 8 h et 18 h", "Puissance souscrite de 36 kVA"),
                entreprise.getContraintesContractuelles());
        assertThrows(IllegalArgumentException.class, () -> entreprise.ajouterContrainte(null));
        assertThrows(IllegalArgumentException.class, () -> entreprise.ajouterContrainte("  "));
        assertThrows(UnsupportedOperationException.class,
                () -> entreprise.getContraintesContractuelles().add("ajout direct"));
    }
}
