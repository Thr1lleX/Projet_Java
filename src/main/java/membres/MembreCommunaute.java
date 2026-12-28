package membres;

import contrats.Contrat;
import equipements.Equipement;
import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import interfaces.Negociable;
import marche.Offre;
import marche.TypeOffre;
import reseau.Position;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Membre de la communauté : compte, contrat, équipements, historiques et négociation. */
public abstract class MembreCommunaute implements Negociable {

    private final UUID id;
    private final Position position;
    private Contrat contrat;
    private double solde;
    private final double seuilDecouvert; // plancher du solde (<= 0)
    private final Map<LocalDateTime, Double> histConso = new TreeMap<>();
    private final Map<LocalDateTime, Double> histProd = new TreeMap<>();
    private final List<Equipement> equipements = new ArrayList<>();
    private final List<Offre> offresActives = new ArrayList<>();

    protected MembreCommunaute(Position position, Contrat contrat, double soldeInitial, double seuilDecouvert) {
        if (position == null || contrat == null) {
            throw new IllegalArgumentException("Position et contrat obligatoires");
        }
        if (seuilDecouvert > 0) throw new IllegalArgumentException("Le seuil de découvert doit être <= 0");
        if (soldeInitial < seuilDecouvert) {
            throw new IllegalArgumentException("Solde initial inférieur au seuil de découvert");
        }
        this.id = UUID.randomUUID();
        this.position = position;
        this.contrat = contrat;
        this.solde = soldeInitial;
        this.seuilDecouvert = seuilDecouvert;
    }

    public UUID getId() { return id; }
    public Position getPosition() { return position; }
    public Contrat getContrat() { return contrat; }
    public double getSolde() { return solde; }
    public double getSeuilDecouvert() { return seuilDecouvert; }

    public void setContrat(Contrat contrat) {
        if (contrat == null) throw new IllegalArgumentException("Contrat obligatoire");
        this.contrat = contrat;
    }

    /**
     * Applique une variation au solde (négative pour un débit).
     * @throws SoldeInsuffisantException si le nouveau solde passerait sous le seuil de découvert
     */
    public void mettreAJourSolde(double delta) throws SoldeInsuffisantException {
        if (solde + delta < seuilDecouvert) {
            throw new SoldeInsuffisantException(solde, delta, seuilDecouvert);
        }
        solde += delta;
    }

    /** Enregistre consommation et production (kWh >= 0) pour un instant. */
    public void ajouterHistorique(LocalDateTime instant, double consommation, double production) {
        if (instant == null) throw new IllegalArgumentException("Instant obligatoire");
        if (consommation < 0 || production < 0) {
            throw new IllegalArgumentException("Valeurs négatives interdites");
        }
        histConso.merge(instant, consommation, Double::sum);
        histProd.merge(instant, production, Double::sum);
    }

    public Map<LocalDateTime, Double> getHistConso() { return Collections.unmodifiableMap(histConso); }
    public Map<LocalDateTime, Double> getHistProd() { return Collections.unmodifiableMap(histProd); }

    // ---- équipements ----
    public void ajouterEquipement(Equipement equipement) {
        if (equipement == null) throw new IllegalArgumentException("Équipement obligatoire");
        equipements.add(equipement);
    }

    public List<Equipement> getEquipements() { return Collections.unmodifiableList(equipements); }

    /** @return les équipements de ce type (classe ou interface), ex. {@code Producteur.class} */
    public <T> List<T> getEquipementsParType(Class<T> type) {
        List<T> resultat = new ArrayList<>();
        for (Equipement e : equipements) {
            if (type.isInstance(e)) resultat.add(type.cast(e));
        }
        return resultat;
    }

    // ---- Negociable ----

    /**
     * Ajoute une offre aux offres actives du membre. Le membre ne connaît pas le marché :
     * c'est le gestionnaire de communauté qui lit {@link #getOffresActives()} et dépose
     * les offres dans le carnet.
     */
    @Override
    public void proposerOffre(Offre offre) throws OffreInvalideException {
        if (offre == null || !offre.getMembreEmetteur().equals(this)) {
            throw new OffreInvalideException("L'offre doit être émise par ce membre");
        }
        offresActives.add(offre);
    }

    @Override
    public void accepterOffre(Offre offre) throws OffreInvalideException, SoldeInsuffisantException {
        if (offre == null || offre.getMembreEmetteur().equals(this)) {
            throw new OffreInvalideException("Impossible d'accepter sa propre offre");
        }
        if (offre.getType() == TypeOffre.VENTE) {
            double cout = offre.getQuantite() * offre.getPrixLimite();
            if (solde - cout < seuilDecouvert) {
                throw new SoldeInsuffisantException(solde, -cout, seuilDecouvert);
            }
        }
    }

    @Override
    public void retirerOffre(Offre offre) throws OffreInvalideException {
        if (!offresActives.remove(offre)) {
            throw new OffreInvalideException("Offre inconnue pour ce membre");
        }
    }

    /** @return les offres proposées, ni retirées ni épuisées (liste non modifiable) */
    public List<Offre> getOffresActives() {
        return offresActives.stream().filter(offre -> !offre.estEpuisee()).toList();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof MembreCommunaute m && id.equals(m.id));
    }

    @Override
    public int hashCode() { return id.hashCode(); }
}
