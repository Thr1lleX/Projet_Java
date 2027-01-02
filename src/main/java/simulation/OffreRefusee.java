package simulation;

import marche.Offre;

/**
 * Offre manuelle qu'on n'a pas pu accepter. Soit elle est trop grande, soit le membre veut
 * vendre alors qu'il manque d'énergie (ou l'inverse).
 *
 * @param offre      l'offre en question
 * @param disponible ce que le membre pouvait encore proposer (kWh)
 */
public record OffreRefusee(Offre offre, double disponible) {
}
