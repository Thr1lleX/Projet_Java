package membres;

import contrats.Contrat;
import reseau.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Professionnel : seuil de découvert élevé, volume contractuel minimum. */
public class ProsommateurProfessionnel extends MembreCommunaute {

    public static final double SEUIL_DECOUVERT = -5000.0;

    private double volumeContractuelMin; // kWh
    private final List<String> contraintesContractuelles = new ArrayList<>();

    public ProsommateurProfessionnel(Position position, Contrat contrat, double soldeInitial,
                                     double volumeContractuelMin) {
        super(position, contrat, soldeInitial, SEUIL_DECOUVERT);
        setVolumeContractuelMin(volumeContractuelMin);
    }

    public double getVolumeContractuelMin() { return volumeContractuelMin; }

    public void setVolumeContractuelMin(double volumeContractuelMin) {
        if (volumeContractuelMin < 0) throw new IllegalArgumentException("Volume négatif interdit");
        this.volumeContractuelMin = volumeContractuelMin;
    }

    public void ajouterContrainte(String contrainte) {
        if (contrainte == null || contrainte.isBlank()) {
            throw new IllegalArgumentException("Contrainte vide interdite");
        }
        contraintesContractuelles.add(contrainte);
    }

    public List<String> getContraintesContractuelles() {
        return Collections.unmodifiableList(contraintesContractuelles);
    }

    /** @return true si le volume consommé atteint le minimum contractuel */
    public boolean respecteVolumeMin(double volumeConsomme) {
        return volumeConsomme >= volumeContractuelMin;
    }
}