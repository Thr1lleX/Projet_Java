package membres;

import contrats.Contrat;
import equipements.Equipement;
import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import interfaces.Negociable;
import marche.Offre;
import marche.TypeOffre;
import reseau.Position;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Membre de la communauté : compte, contrat, équipements, historiques et négociation. */
public abstract class MembreCommunaute implements Negociable, Serializable {

    /** Identifiant unique, généré à la création. */
    private final UUID id;
    /** Emplacement dans le réseau. */
    private final Position position;
    /** Contrat d'énergie en cours. */
    private Contrat contrat;
    /** Solde du compte, en euros. */
    private double solde;
    /** Plancher du solde, en euros, négatif ou nul. */
    private final double seuilDecouvert;
    /** Consommation par instant, en kWh, triée par date. */
    private final Map<LocalDateTime, Double> histConso = new TreeMap<>();
    /** Production par instant, en kWh, triée par date. */
    private final Map<LocalDateTime, Double> histProd = new TreeMap<>();
    /** Équipements du membre. */
    private final List<Equipement> equipements = new ArrayList<>();
    /** Offres proposées par le membre et non retirées. */
    private final List<Offre> offresActives = new ArrayList<>();

    /**
     * Crée un membre sans équipement ni historique.
     *
     * @param position       emplacement dans le réseau
     * @param contrat        contrat d'énergie
     * @param soldeInitial   solde de départ en euros, au moins égal au seuil
     * @param seuilDecouvert plancher du solde en euros, négatif ou nul
     * @throws IllegalArgumentException si un paramètre est absent ou hors limites
     */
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

    /** {@return l'identifiant du membre} */
    public UUID getId() { return id; }

    /** {@return l'emplacement du membre dans le réseau} */
    public Position getPosition() { return position; }

    /** {@return le contrat en cours} */
    public Contrat getContrat() { return contrat; }

    /** {@return le solde du compte, en euros} */
    public double getSolde() { return solde; }

    /** {@return le plancher du solde, en euros} */
    public double getSeuilDecouvert() { return seuilDecouvert; }

    /**
     * Remplace le contrat en cours.
     *
     * @param contrat nouveau contrat
     * @throws IllegalArgumentException si le contrat est nul
     */
    public void setContrat(Contrat contrat) {
        if (contrat == null) throw new IllegalArgumentException("Contrat obligatoire");
        this.contrat = contrat;
    }

    /**
     * Applique une variation au solde.
     *
     * @param delta variation en euros, négative pour un débit
     * @throws SoldeInsuffisantException si le nouveau solde passerait sous le seuil de découvert
     */
    public void mettreAJourSolde(double delta) throws SoldeInsuffisantException {
        if (solde + delta < seuilDecouvert) {
            throw new SoldeInsuffisantException(solde, delta, seuilDecouvert);
        }
        solde += delta;
    }

    /**
     * Enregistre la consommation et la production d'un instant. Deux enregistrements au même
     * instant s'additionnent.
     *
     * @param instant      instant simulé
     * @param consommation énergie consommée en kWh, positive ou nulle
     * @param production   énergie produite en kWh, positive ou nulle
     * @throws IllegalArgumentException si l'instant est nul ou si une valeur est négative
     */
    public void ajouterHistorique(LocalDateTime instant, double consommation, double production) {
        if (instant == null) throw new IllegalArgumentException("Instant obligatoire");
        if (consommation < 0 || production < 0) {
            throw new IllegalArgumentException("Valeurs négatives interdites");
        }
        histConso.merge(instant, consommation, Double::sum);
        histProd.merge(instant, production, Double::sum);
    }

    /** {@return la consommation par instant, en kWh (non modifiable)} */
    public Map<LocalDateTime, Double> getHistConso() { return Collections.unmodifiableMap(histConso); }

    /** {@return la production par instant, en kWh (non modifiable)} */
    public Map<LocalDateTime, Double> getHistProd() { return Collections.unmodifiableMap(histProd); }

    // ---- équipements ----
    /**
     * Ajoute un équipement au membre.
     *
     * @param equipement équipement à ajouter
     * @throws IllegalArgumentException si l'équipement est nul
     */
    public void ajouterEquipement(Equipement equipement) {
        if (equipement == null) throw new IllegalArgumentException("Équipement obligatoire");
        equipements.add(equipement);
    }

    /** {@return les équipements du membre (non modifiable)} */
    public List<Equipement> getEquipements() { return Collections.unmodifiableList(equipements); }

    /**
     * Filtre les équipements par type, classe ou interface, par exemple
     * {@code Producteur.class}.
     *
     * @param type type recherché
     * @param <T>  type des équipements renvoyés
     * @return les équipements de ce type, dans l'ordre d'ajout
     */
    public <T> List<T> getEquipementsParType(Class<T> type) {
        List<T> resultat = new ArrayList<>();
        for (Equipement e : equipements) {
            if (!e.estEnPanne() && type.isInstance(e)) resultat.add(type.cast(e));
        }
        return resultat;
    }

    // ---- Negociable ----

    /**
     * Garde l'offre chez le membre. Il ne connaît pas le marché, c'est la simulation qui vient
     * chercher ses offres avec {@link #getOffresActives()} pour les mettre dans le carnet.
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

    /** {@return les offres proposées, ni retirées ni épuisées (liste non modifiable)} */
    public List<Offre> getOffresActives() {
        List<Offre> restantes = new ArrayList<>();
        for (Offre offre : offresActives) {
            if (!offre.estEpuisee()) {
                restantes.add(offre);
            }
        }
        return Collections.unmodifiableList(restantes);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof MembreCommunaute m && id.equals(m.id));
    }

    @Override
    public int hashCode() { return id.hashCode(); }
}
