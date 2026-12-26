package interfaces;

import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import marche.Offre;

/** Capacité à participer à des négociations sur le marché (ISP : 3 méthodes seulement). */
public interface Negociable {

    /** Publie une offre émise par ce participant. */
    void proposerOffre(Offre offre) throws OffreInvalideException;

    /** Accepte l'offre d'un autre participant (vérifie sa capacité financière). */
    void accepterOffre(Offre offre) throws OffreInvalideException, SoldeInsuffisantException;

    /** Retire une offre précédemment proposée. */
    void retirerOffre(Offre offre) throws OffreInvalideException;
}