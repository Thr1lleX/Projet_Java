package console;

import marche.MarcheEnergie;
import marche.StrategieTarification;
import reseau.ConditionsEnvironnementales;
import reseau.MeteoJournaliere;
import reseau.ZoneReseau;
import simulation.EtapeMarche;
import simulation.GestionnaireCommunaute;
import simulation.PasDeTemps;
import simulation.ScenarioDemonstration;

import java.time.LocalDate;

/** Démarre une nouvelle simulation, sans aucun membre. */
public final class ActionNouvelleCommunaute implements ActionMenu {

    @Override
    public String libelle() {
        return "Créer une nouvelle communauté";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        saisie.afficher("La simulation en cours sera remplacée. Entrée garde la valeur entre crochets.");
        // On propose la date du scénario, car la météo par défaut correspond à un mois de juin.
        LocalDate debut = saisie.lireDate("Premier jour simulé (AAAA-MM-JJ)",
                ScenarioDemonstration.DEBUT.toLocalDate());

        double capacite = saisie.lireNombre("Capacité du réseau local (kWh par heure)", 0.1, 1e6, 15);
        double pertes = saisie.lireNombre("Part d'énergie perdue par km (0 à 1)", 0, 1, 0.02);

        TypeTarification type = TypeTarification.demander(saisie);
        StrategieTarification strategie = type.creer(saisie);

        double soleil = saisie.lireNombre("Ensoleillement à midi (W/m²)", 0, 1500, 900);
        double vent = saisie.lireNombre("Vitesse du vent (m/s)", 0, 100, 6);
        double temperature = saisie.lireNombre("Température moyenne (°C)", -50, 60, 19);
        double amplitude = saisie.lireNombre("Écart entre la moyenne et le maximum (°C)", 0, 40, 6);

        ConditionsEnvironnementales conditions = new ConditionsEnvironnementales(0, vent, temperature);
        ZoneReseau zone = new ZoneReseau(capacite, pertes, conditions);
        MarcheEnergie marche = new MarcheEnergie(strategie);
        EtapeMarche etapeMarche = new EtapeMarche(marche);
        MeteoJournaliere meteo = new MeteoJournaliere(soleil, vent, temperature, amplitude);
        GestionnaireCommunaute gestionnaire = new GestionnaireCommunaute(zone, etapeMarche,
                PasDeTemps.HEURE, debut.atStartOfDay(), meteo);
        session.demarrer(gestionnaire);
        saisie.afficher("Communauté créée. Ajoutez maintenant des membres et leurs équipements.");
    }
}
