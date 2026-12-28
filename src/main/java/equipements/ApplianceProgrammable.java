package equipements;

import interfaces.Pilotable;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

/** Appareil dont le fonctionnement peut être décalé selon le prix de l'énergie. */
public abstract class ApplianceProgrammable extends SourceConsommation implements Pilotable {

    private boolean actif;
    private LocalDateTime instantProgramme;

    protected ApplianceProgrammable(String nom, ZoneReseau zone, double puissanceConsommee) {
        super(nom, zone, puissanceConsommee);
    }

    public boolean estActif() { return actif; }
    public LocalDateTime getInstantProgramme() { return instantProgramme; }

    @Override public void activer() { actif = true; }
    @Override public void desactiver() { actif = false; }

    @Override
    public void reprogrammer(LocalDateTime instant) {
        if (instant == null) throw new IllegalArgumentException("Instant obligatoire");
        this.instantProgramme = instant;
    }

    /**
     * Décale le démarrage si le prix courant dépasse le seuil.
     * @return true si l'appareil a été reporté
     */
    public boolean decalerSelonPrix(double prixCourant, double seuilPrix, LocalDateTime instant) {
        // TODO : si prixCourant > seuilPrix, reprogrammer vers un créneau moins cher
        throw new UnsupportedOperationException("TODO");
    }
}