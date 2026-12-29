package membres;

import contrats.Contrat;
import reseau.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Professionnel : seuil de découvert élevé, volume contractuel minimum. */
public class ProsommateurProfessionnel extends MembreCommunaute {

    /** Plancher du solde d'un professionnel, en euros. */
    public static final double SEUIL_DECOUVERT = -5000.0;

    /** Volume minimal à consommer selon le contrat, en kWh. */
    private double volumeContractuelMin;
    /** Contraintes contractuelles, en texte libre. */
    private final List<String> contraintesContractuelles = new ArrayList<>();

    /**
     * Crée un professionnel.
     *
     * @param position             emplacement dans le réseau
     * @param contrat              contrat d'énergie
     * @param soldeInitial         solde de départ, en euros
     * @param volumeContractuelMin volume minimal à consommer en kWh, positif ou nul
     * @throws IllegalArgumentException si un paramètre est absent ou hors limites
     */
    public ProsommateurProfessionnel(Position position, Contrat contrat, double soldeInitial,
                                     double volumeContractuelMin) {
        super(position, contrat, soldeInitial, SEUIL_DECOUVERT);
        setVolumeContractuelMin(volumeContractuelMin);
    }

    /** {@return le volume minimal à consommer, en kWh} */
    public double getVolumeContractuelMin() { return volumeContractuelMin; }

    /**
     * Modifie le volume minimal à consommer.
     *
     * @param volumeContractuelMin volume en kWh, positif ou nul
     * @throws IllegalArgumentException si le volume est négatif
     */
    public void setVolumeContractuelMin(double volumeContractuelMin) {
        if (volumeContractuelMin < 0) throw new IllegalArgumentException("Volume négatif interdit");
        this.volumeContractuelMin = volumeContractuelMin;
    }

    /**
     * Ajoute une contrainte contractuelle.
     *
     * @param contrainte description, non vide
     * @throws IllegalArgumentException si la description est nulle ou vide
     */
    public void ajouterContrainte(String contrainte) {
        if (contrainte == null || contrainte.isBlank()) {
            throw new IllegalArgumentException("Contrainte vide interdite");
        }
        contraintesContractuelles.add(contrainte);
    }

    /** {@return les contraintes contractuelles (non modifiable)} */
    public List<String> getContraintesContractuelles() {
        return Collections.unmodifiableList(contraintesContractuelles);
    }

    /**
     * Indique si le volume minimal du contrat est atteint.
     *
     * @param volumeConsomme énergie consommée, en kWh
     * @return {@code true} si le volume atteint le minimum contractuel
     */
    public boolean respecteVolumeMin(double volumeConsomme) {
        return volumeConsomme >= volumeContractuelMin;
    }
}