package commun;

import contrats.Contrat;
import contrats.ContratFixe;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Objets communs aux tests du noyau (membres, marché, réseau), pour ne pas
 * répéter leur construction dans chaque classe de test.
 */
public final class JeuDeTest {

    /** Tolérance des comparaisons de nombres à virgule. */
    public static final double DELTA = 1e-9;

    /** Un midi de semaine : ni pointe du soir, ni nuit. Le contrat de test est valide. */
    public static final LocalDateTime MIDI = LocalDateTime.of(2026, 6, 15, 12, 0);

    private JeuDeTest() {
    }

    /** @return contrat à 0,20 €/kWh, valide toute l'année 2026 */
    public static Contrat contratValide() {
        return new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 0.20);
    }

    /** @return membre résidentiel (découvert autorisé : -50 €), situé à l'origine */
    public static MembreCommunaute membre(double solde) {
        return new ProsommateurResidentiel(new Position(0, 0), contratValide(), solde, 2);
    }

    /** @return zone sans pertes, de la capacité donnée (kWh par pas de temps) */
    public static ZoneReseau zone(double capacite) {
        return new ZoneReseau(capacite, 0, new ConditionsEnvironnementales(0, 0, 15));
    }
}
