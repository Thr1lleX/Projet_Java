package marche;

import commun.JeuDeTest;
import membres.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de {@link Transaction} et du cycle de vie décrit par {@link StatutTransaction}. */
class TransactionTest {

    private MembreCommunaute vendeur;
    private MembreCommunaute acheteur;
    private Transaction transaction;

    @BeforeEach
    void setUp() {
        vendeur = JeuDeTest.membre(100);
        acheteur = JeuDeTest.membre(100);
        transaction = new Transaction(MIDI, 3, 0.15, vendeur, acheteur);
    }

    @Test
    @DisplayName("À la création : attributs conservés, statut PROPOSEE, montant = quantité × prix")
    void etatInitial() {
        assertEquals(MIDI, transaction.getHorodatage());
        assertEquals(3.0, transaction.getQuantite(), DELTA);
        assertEquals(0.15, transaction.getPrix(), DELTA);
        assertSame(vendeur, transaction.getVendeur());
        assertSame(acheteur, transaction.getAcheteur());
        assertEquals(StatutTransaction.PROPOSEE, transaction.getStatut());
        assertEquals(0.45, transaction.getMontant(), DELTA);
    }

    @Test
    @DisplayName("Le constructeur refuse un paramètre absent, une quantité ou un prix invalide")
    void constructeurRefuseParametresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new Transaction(null, 1, 1, vendeur, acheteur));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(MIDI, 1, 1, null, acheteur));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(MIDI, 1, 1, vendeur, null));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(MIDI, 0, 1, vendeur, acheteur));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(MIDI, 1, -1, vendeur, acheteur));
        // On ne peut pas se vendre de l'énergie à soi-même.
        assertThrows(IllegalArgumentException.class, () -> new Transaction(MIDI, 1, 1, vendeur, vendeur));
    }

    @Test
    @DisplayName("Depuis PROPOSEE : annulation et rejet réseau permis, EXECUTEE et PROPOSEE interdits")
    void depuisProposee() {
        assertThrows(IllegalStateException.class, () -> transaction.setStatut(StatutTransaction.EXECUTEE));
        assertThrows(IllegalStateException.class, () -> transaction.setStatut(StatutTransaction.PROPOSEE));
        assertEquals(StatutTransaction.PROPOSEE, transaction.getStatut());

        transaction.setStatut(StatutTransaction.REJETEE_RESEAU);
        assertEquals(StatutTransaction.REJETEE_RESEAU, transaction.getStatut());

        Transaction autre = new Transaction(MIDI, 1, 1, vendeur, acheteur);
        autre.setStatut(StatutTransaction.ANNULEE);
        assertEquals(StatutTransaction.ANNULEE, autre.getStatut());
    }

    @Test
    @DisplayName("Depuis ACCEPTEE : annulation permise, rejet réseau et retour en arrière interdits")
    void depuisAcceptee() {
        transaction.setStatut(StatutTransaction.ACCEPTEE);
        assertThrows(IllegalStateException.class, () -> transaction.setStatut(StatutTransaction.REJETEE_RESEAU));
        assertThrows(IllegalStateException.class, () -> transaction.setStatut(StatutTransaction.PROPOSEE));
        transaction.setStatut(StatutTransaction.ANNULEE);
        assertEquals(StatutTransaction.ANNULEE, transaction.getStatut());
    }

    @Test
    @DisplayName("Aucune transition n'est possible depuis un statut final")
    void statutsFinaux() {
        StatutTransaction[] finaux = {StatutTransaction.ANNULEE, StatutTransaction.REJETEE_RESEAU};
        for (StatutTransaction statutFinal : finaux) {
            Transaction t = new Transaction(MIDI, 1, 1, vendeur, acheteur);
            t.setStatut(statutFinal);
            assertAucuneTransition(t);
        }
        transaction.setStatut(StatutTransaction.ACCEPTEE);
        transaction.setStatut(StatutTransaction.EXECUTEE);
        assertEquals(StatutTransaction.EXECUTEE, transaction.getStatut());
        assertAucuneTransition(transaction);
    }

    private static void assertAucuneTransition(Transaction t) {
        for (StatutTransaction nouveau : StatutTransaction.values()) {
            assertThrows(IllegalStateException.class, () -> t.setStatut(nouveau));
        }
    }

    @Test
    @DisplayName("estFinal distingue les statuts définitifs des statuts intermédiaires")
    void estFinal() {
        assertFalse(StatutTransaction.PROPOSEE.estFinal());
        assertFalse(StatutTransaction.ACCEPTEE.estFinal());
        assertTrue(StatutTransaction.EXECUTEE.estFinal());
        assertTrue(StatutTransaction.ANNULEE.estFinal());
        assertTrue(StatutTransaction.REJETEE_RESEAU.estFinal());
    }
}
