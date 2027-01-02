package equipements;

import reseau.ZoneReseau;

/**
 * Batterie stationnaire. Tout son comportement (puissance maximale, rendement,
 * usure) est hérité de {@link Stockage}.
 * <p>
 * Une même classe sert à deux usages, qui ne diffèrent que par l'appartenance :
 * <ul>
 *   <li><b>batterie domestique</b> : elle figure dans la liste des équipements d'un
 *       membre de la communauté, seul à l'utiliser ;</li>
 *   <li><b>batterie communautaire</b> : elle n'appartient à aucun membre et est
 *       détenue par le gestionnaire de la communauté, au service de tous.</li>
 * </ul>
 */
public class Batterie extends Stockage {

    /**
     * Crée une batterie, vide et neuve.
     *
     * @param nom             nom de l'équipement (non vide)
     * @param zone            zone réseau de rattachement (non nulle)
     * @param capacite        capacité nominale en kWh, strictement positive
     * @param tauxDegradation perte de capacité par cycle, dans [0 ; 1]
     * @param puissanceMax    puissance maximale de charge et de décharge en kW,
     *                        strictement positive
     * @param rendement       rendement de charge et de décharge, dans ]0 ; 1]
     * @throws IllegalArgumentException si un paramètre est hors limites
     */
    public Batterie(String nom, ZoneReseau zone, double capacite,
            double tauxDegradation, double puissanceMax, double rendement) {
        super(nom, zone, capacite, tauxDegradation, puissanceMax, rendement);
    }
}
