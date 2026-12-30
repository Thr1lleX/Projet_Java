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
import reseau.ZoneReseau;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Crée les offres horaires depuis les bilans et exécute leur appariement. */
public final class EtapeMarche {

    /** Évite de créer des offres et des résidus dus aux seuls arrondis numériques. */
    public static final double TOLERANCE_KWH = 1e-9;

    /** Marché sur lequel les offres sont déposées. */
    private final MarcheEnergie marche;
    /** Règle qui fixe le prix limite de chaque offre. */
    private final PolitiquePrixLimite politiquePrixLimite;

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

    /**
     * Crée une offre de vente pour chaque excédent, une demande pour chaque déficit,
     * apparie le carnet puis renvoie les résultats de ce cycle.
     *
     * @param bilan bilan énergétique de l'heure
     * @param zone  zone réseau traversée par les échanges
     * @return les transactions, alertes, résidus et contrats invalides de l'heure
     * @throws IllegalArgumentException si un paramètre est nul
     */
    public ResultatMarcheHoraire executer(BilanHoraire bilan, ZoneReseau zone) {
        if (bilan == null || zone == null) throw new IllegalArgumentException("Bilan et zone obligatoires");

        Map<MembreCommunaute, Offre> offresCreees = new LinkedHashMap<>();
        Map<MembreCommunaute, Double> quantitesInitiales = new LinkedHashMap<>();
        List<MembreCommunaute> contratsExpires = new ArrayList<>();
        for (Map.Entry<MembreCommunaute, BilanMembre> entree : bilan.getBilansParMembre().entrySet()) {
            double solde = entree.getValue().bilanRestant();
            if (Math.abs(solde) <= TOLERANCE_KWH) continue;
            try {
                double prixLimite = politiquePrixLimite.calculerPrixLimite(
                        entree.getKey(), bilan.getInstant());
                if (!Double.isFinite(prixLimite) || prixLimite < 0) {
                    throw new IllegalArgumentException("Prix limite fini et positif ou nul requis");
                }
                TypeOffre type = solde > 0 ? TypeOffre.VENTE : TypeOffre.ACHAT;
                Offre offre = new Offre(entree.getKey(), type, Math.abs(solde), prixLimite);
                marche.soumettreOffre(offre, bilan.getInstant());
                offresCreees.put(entree.getKey(), offre);
                quantitesInitiales.put(entree.getKey(), Math.abs(solde));
            } catch (ContratInvalideException e) {
                contratsExpires.add(entree.getKey());
                // L'invalidité contractuelle bloque l'échange, pas le constat du déficit physique.
            } catch (OffreInvalideException e) {
                throw new IllegalStateException("Le bilan a produit une offre invalide", e);
            }
        }

        int nombreAlertesAvant = zone.getAlertes().size();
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
        return new ResultatMarcheHoraire(bilan.getInstant(), transactions, alertesCycle,
                excedents, deficits, contratsExpires);
    }
}
