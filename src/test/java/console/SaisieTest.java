package console;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class SaisieTest {

    private final ByteArrayOutputStream ecran = new ByteArrayOutputStream();

    /** Saisie dont les réponses sont écrites d'avance, une par ligne. */
    private Saisie saisie(String... reponses) {
        return new Saisie(new Scanner(String.join("\n", reponses) + "\n"),
                new PrintStream(ecran, true, StandardCharsets.UTF_8));
    }

    private String affichage() {
        return ecran.toString(StandardCharsets.UTF_8);
    }

    @Test
    void refuseUnParametreNul() {
        assertThrows(IllegalArgumentException.class, () -> new Saisie(null, System.out));
        assertThrows(IllegalArgumentException.class, () -> new Saisie(new Scanner(""), null));
    }

    @Test
    void lireTexteRedemandeSiVideEtRetireLesEspaces() {
        assertEquals("Maison bleue", saisie("", "   ", "  Maison bleue ").lireTexte("Nom"));
        assertTrue(affichage().contains("Nom"));
    }

    @Test
    void lireEntierRedemandeSiInvalideOuHorsBornes() {
        assertEquals(3, saisie("abc", "", "2.5", "0", "6", " 3 ").lireEntier("Choix", 1, 5));
    }

    @Test
    void lireEntierAccepteLesBornes() {
        assertEquals(1, saisie("1").lireEntier("Choix", 1, 5));
        assertEquals(5, saisie("5").lireEntier("Choix", 1, 5));
    }

    @Test
    void lireNombreAccepteVirguleEtPoint() {
        assertEquals(0.5, saisie("0,5").lireNombre("Rendement", 0, 1, 0.9));
        assertEquals(0.5, saisie("0.5").lireNombre("Rendement", 0, 1, 0.9));
    }

    @Test
    void lireNombreRenvoieLaValeurParDefautSiVide() {
        assertEquals(0.9, saisie("").lireNombre("Rendement", 0, 1, 0.9));
    }

    @Test
    void lireNombreRedemandeSiInvalideOuHorsBornes() {
        assertEquals(1, saisie("abc", "NaN", "-0,1", "1,1", "1").lireNombre("Rendement", 0, 1, 0.9));
    }

    @Test
    void lireDateRedemandeSiInvalide() {
        assertEquals(LocalDate.of(2026, 6, 15),
                saisie("15/06/2026", "2026-02-30", "2026-06-15").lireDate("Début"));
    }

    @Test
    void lireTexteEtDateRenvoientLaValeurParDefautSiVide() {
        LocalDate defaut = LocalDate.of(2026, 6, 15);
        assertEquals("Batterie", saisie("").lireTexte("Nom", "Batterie"));
        assertEquals("Ma batterie", saisie(" Ma batterie ").lireTexte("Nom", "Batterie"));
        assertEquals(defaut, saisie("").lireDate("Début", defaut));
        assertEquals(LocalDate.of(2027, 1, 1), saisie("demain", "2027-01-01").lireDate("Début", defaut));
    }

    @Test
    void choisirAfficheLesOptionsEtRenvoieCelleChoisie() {
        List<String> options = List.of("fixe", "variable");

        assertEquals("variable", saisie("0", "3", "2").choisir("Contrat", options, String::toUpperCase));
        assertTrue(affichage().contains("FIXE"));
        assertTrue(affichage().contains("VARIABLE"));
    }

    @Test
    void choisirRefuseUneListeVide() {
        assertThrows(IllegalArgumentException.class,
                () -> saisie("1").choisir("Contrat", List.<String>of(), String::toString));
    }

    @Test
    void finDeLentreeNeBouclePas() {
        assertThrows(NoSuchElementException.class, () -> saisie("abc").lireEntier("Choix", 1, 5));
    }
}
