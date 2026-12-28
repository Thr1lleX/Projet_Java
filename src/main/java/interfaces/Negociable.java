package interfaces;

import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import marche.Offre;

/** Capacité à participer à des négociations sur le marché (ISP : 3 méthodes seulement). */
public interface Negociable {

    /** Propose une offre ; le gestionnaire la transmettra ensuite au marché. */
    void proposerOffre(Offre offre) throws OffreInvalideException;

    /** Accepte l'offre d'un autre participant (vérifie sa capacité financière). */
    void accepterOffre(Offre offre) throws OffreInvalideException, SoldeInsuffisantException;

    /** Retire une offre précédemment proposée. */
    void retirerOffre(Offre offre) throws OffreInvalideException;
}
