package interfaces;

import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import marche.Offre;

/** Capacité à participer à des négociations sur le marché (ISP : 3 méthodes seulement). */
public interface Negociable {

    /**
     * Propose une offre ; le gestionnaire la transmettra ensuite au marché.
     *
     * @param offre offre émise par ce participant
     * @throws OffreInvalideException si l'offre est nulle ou émise par un autre participant
     */
    void proposerOffre(Offre offre) throws OffreInvalideException;

    /**
     * Accepte l'offre d'un autre participant, après contrôle de sa capacité financière.
     *
     * @param offre offre émise par un autre participant
     * @throws OffreInvalideException    si l'offre est nulle ou émise par ce participant
     * @throws SoldeInsuffisantException si le solde ne permet pas de payer l'offre
     */
    void accepterOffre(Offre offre) throws OffreInvalideException, SoldeInsuffisantException;

    /**
     * Retire une offre précédemment proposée.
     *
     * @param offre offre à retirer
     * @throws OffreInvalideException si l'offre n'a pas été proposée par ce participant
     */
    void retirerOffre(Offre offre) throws OffreInvalideException;
}
