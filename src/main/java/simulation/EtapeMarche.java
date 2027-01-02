package simulation;

import exceptions.ContratInvalideException;
import exceptions.OffreInvalideException;
import marche.MarcheEnergie;
import marche.Offre;
import marche.StatutTransaction;
import marche.Transaction;
import marche.TypeOffre;
import membres.MembreCommunaute;
import reseau.AlerteReseau;
import reseau.TypeAlerte;
import reseau.ZoneReseau;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Crée les offres horaires depuis les bilans et exécute leur appariement.
 * <p>
 * Les offres passées à la main sont déposées en premier, tant que le membre a assez d'énergie.
 * Celles qui sont trop grandes ou dans le mauvais sens sont refusées, et ce qui reste part dans
 * l'offre automatique.
 */
public final class EtapeMarche implements Serializable {

    /** Évite de créer des offres et des résidus dus aux seuls arrondis numériques. */
    public static final double TOLERANCE_KWH = 1e-9;

    /** Marché sur lequel les offres sont déposées. */
    private final MarcheEnergie marche;
    /** Règle qui fixe le prix limite de chaque offre. */
    private final PolitiquePrixLimite politiquePrixLimite;
    /** Copie des offres de la dernière heure, prise avant l'appariement. */
    private List<Offre> dernierCarnet = List.of();

    /**
     * Crée une étape de marché dont le prix limite est le prix contractuel d'un kWh.
     *
     * @param marche marché sur lequel les offres sont déposées
     * @throws IllegalArgumentException si le marché est nul
     */
    public EtapeMarche(MarcheEnergie marche) {
        this(marche, (membre, instant) -> membre.getContrat().calculerFacture(1.0, instant));
    }

    /**
     * Crée une étape de marché.
     *
     * @param marche              marché sur lequel les offres sont déposées
     * @param politiquePrixLimite règle qui fixe le prix limite de chaque offre
     * @throws IllegalArgumentException si un paramètre est nul
     */
    public EtapeMarche(MarcheEnergie marche, PolitiquePrixLimite politiquePrixLimite) {
        if (marche == null) throw new IllegalArgumentException("Marché obligatoire");
        if (politiquePrixLimite == null) throw new IllegalArgumentException("Politique de prix obligatoire");
        this.marche = marche;
        this.politiquePrixLimite = politiquePrixLimite;
    }

    /** {@return le marché, par exemple pour changer sa règle d'appariement} */
    public MarcheEnergie getMarche() { return marche; }

    /**
     * Donne le carnet tel qu'il était avant les échanges de la dernière heure. Le vrai carnet est
     * vidé à la fin de chaque heure, il n'y aurait donc plus rien à afficher.
     *
     * @return les ventes puis les achats, liste vide si aucune heure n'a été simulée
     */
    public List<Offre> getDernierCarnet() { return dernierCarnet; }

    /**
     * Crée une offre de vente pour chaque excédent, une demande pour chaque déficit,
     * apparie le carnet puis renvoie les résultats de ce cycle.
     *
     * @param bilan bilan énergétique de l'heure
     * @param zone  zone réseau traversée par les échanges
     * @return les transactions, alertes, résidus, contrats invalides et offres refusées de l'heure
     * @throws IllegalArgumentException si un paramètre est nul
     */
    public ResultatMarcheHoraire executer(BilanHoraire bilan, ZoneReseau zone) {
        if (bilan == null || zone == null) throw new IllegalArgumentException("Bilan et zone obligatoires");

        Map<MembreCommunaute, Offre> offresCreees = new LinkedHashMap<>();
        Map<MembreCommunaute, Double> quantitesInitiales = new LinkedHashMap<>();
        List<MembreCommunaute> contratsExpires = new ArrayList<>();
        List<Offre> offresManuelles = new ArrayList<>();
        List<OffreRefusee> offresRefusees = new ArrayList<>();
        // Compté avant les dépôts, car un contrat expiré crée déjà une alerte à ce moment-là.
        int nombreAlertesAvant = zone.getAlertes().size();
        for (Map.Entry<MembreCommunaute, BilanMembre> entree : bilan.getBilansParMembre().entrySet()) {
            double solde = entree.getValue().bilanRestant();
            List<Offre> offresDuMembre = retirerOffresManuelles(entree.getKey());
            if (Math.abs(solde) <= TOLERANCE_KWH) {
                for (Offre manuelle : offresDuMembre) {
                    offresRefusees.add(new OffreRefusee(manuelle, 0));
                }
                continue;
            }
            try {
                double prixLimite = politiquePrixLimite.calculerPrixLimite(
                        entree.getKey(), bilan.getInstant());
                if (!Double.isFinite(prixLimite) || prixLimite < 0) {
                    throw new IllegalArgumentException("Prix limite fini et positif ou nul requis");
                }
                TypeOffre type = solde > 0 ? TypeOffre.VENTE : TypeOffre.ACHAT;

                double reste = Math.abs(solde);
                for (Offre manuelle : offresDuMembre) {
                    if (manuelle.getType() != type) {
                        offresRefusees.add(new OffreRefusee(manuelle, 0)); // mauvais sens
                    } else if (manuelle.getQuantite() > reste + TOLERANCE_KWH) {
                        offresRefusees.add(new OffreRefusee(manuelle, reste)); // trop grande
                    } else {
                        marche.soumettreOffre(manuelle, bilan.getInstant());
                        offresManuelles.add(manuelle);
                        reste = reste - manuelle.getQuantite();
                    }
                }

                if (reste > TOLERANCE_KWH) {
                    Offre offre = new Offre(entree.getKey(), type, reste, prixLimite);
                    marche.soumettreOffre(offre, bilan.getInstant());
                    offresCreees.put(entree.getKey(), offre);
                }
                quantitesInitiales.put(entree.getKey(), Math.abs(solde));
            } catch (ContratInvalideException e) {
                contratsExpires.add(entree.getKey());
                zone.signalerAlerte(TypeAlerte.CONTRAT_EN_DEFAUT, Math.abs(solde), bilan.getInstant());
                // L'invalidité contractuelle bloque l'échange, pas le constat du déficit physique.
            } catch (OffreInvalideException e) {
                throw new IllegalStateException("Le bilan a produit une offre invalide", e);
            }
        }

        dernierCarnet = java.util.stream.Stream
                .concat(marche.getOffresVente().stream(), marche.getDemandesAchat().stream())
                .map(o -> copier(o))
                .toList();
        List<Transaction> transactions = marche.matcher(zone, bilan.getInstant());
        List<AlerteReseau> alertesCycle = new ArrayList<>(
                zone.getAlertes().subList(nombreAlertesAvant, zone.getAlertes().size()));

        Map<MembreCommunaute, Double> excedents = new LinkedHashMap<>();
        Map<MembreCommunaute, Double> deficits = new LinkedHashMap<>();
        for (Map.Entry<MembreCommunaute, BilanMembre> entree : bilan.getBilansParMembre().entrySet()) {
            double solde = entree.getValue().bilanRestant();
            if (Math.abs(solde) <= TOLERANCE_KWH) continue;
            if (contratsExpires.contains(entree.getKey())) {
                if (solde < 0) deficits.put(entree.getKey(), Math.abs(solde));
                continue;
            }
            double quantiteExecutee = transactions.stream()
                    .filter(t -> t.getStatut() == StatutTransaction.EXECUTEE)
                    .filter(t -> solde > 0 ? t.getVendeur().equals(entree.getKey())
                            : t.getAcheteur().equals(entree.getKey()))
                    .mapToDouble(solde > 0 ? Transaction::getQuantiteInjectee : Transaction::getQuantite)
                    .sum();
            double residu = Math.max(0, quantitesInitiales.get(entree.getKey()) - quantiteExecutee);
            if (residu <= TOLERANCE_KWH) continue;
            if (solde > 0) excedents.put(entree.getKey(), residu);
            else deficits.put(entree.getKey(), residu);
        }

        // Les offres de ce cycle ne doivent pas être reportées sur l'heure suivante.
        offresCreees.values().forEach(marche::retirerOffre);
        for (Offre manuelle : offresManuelles) {
            marche.retirerOffre(manuelle);
        }
        return new ResultatMarcheHoraire(bilan.getInstant(), transactions, alertesCycle,
                excedents, deficits, contratsExpires, offresRefusees);
    }

    /** Copie une offre, car l'appariement réduit la quantité de l'originale. */
    private static Offre copier(Offre o) {
        try {
            return new Offre(o.getMembreEmetteur(), o.getType(), o.getQuantite(), o.getPrixLimite());
        } catch (OffreInvalideException e) {
            throw new IllegalStateException("Offre du carnet invalide", e);
        }
    }

    /** Récupère les offres manuelles du membre et les lui enlève, car elles ne durent qu'une heure. */
    private List<Offre> retirerOffresManuelles(MembreCommunaute membre) {
        List<Offre> offres = membre.getOffresActives();
        for (Offre offre : offres) {
            try {
                membre.retirerOffre(offre);
            } catch (OffreInvalideException e) {
                throw new IllegalStateException("Offre active inconnue de son membre", e);
            }
        }
        return offres;
    }
}
