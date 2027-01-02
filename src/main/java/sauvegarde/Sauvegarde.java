package sauvegarde;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Écrit et relit une simulation dans un fichier, avec la sérialisation de Java.
 * <p>
 * Java suit tout seul les références : on lui donne un {@link EtatSimulation} et il enregistre
 * aussi les membres, leurs équipements, les transactions, etc. Il faut juste que toutes ces
 * classes soient {@link java.io.Serializable}.
 * <p>
 * <b>Limite :</b> si on modifie une classe du projet, les anciens fichiers peuvent devenir
 * illisibles. Ils sont alors refusés avec un message d'erreur.
 */
public final class Sauvegarde {

    /** Classe non instanciable. */
    private Sauvegarde() {
    }

    /**
     * Enregistre une simulation.
     *
     * @param etat    simulation à enregistrer
     * @param fichier fichier à écrire, remplacé s'il existe ; son dossier est créé si besoin
     * @throws IOException si l'écriture échoue
     */
    public static void ecrire(EtatSimulation etat, Path fichier) throws IOException {
        // On prépare tout en mémoire d'abord. Si une classe n'est pas sérialisable, ça plante
        // ici et on n'a pas encore écrasé l'ancienne sauvegarde.
        ByteArrayOutputStream memoire = new ByteArrayOutputStream();
        try (ObjectOutputStream flux = new ObjectOutputStream(memoire)) {
            flux.writeObject(etat);
        }

        Path dossier = fichier.toAbsolutePath().getParent();
        Files.createDirectories(dossier);
        Files.write(fichier, memoire.toByteArray());
    }

    /**
     * Relit une simulation enregistrée par {@link #ecrire}.
     *
     * @param fichier fichier à lire
     * @return la simulation, prête à continuer
     * @throws IOException si le fichier est absent, abîmé, ou s'il vient d'une autre version du
     *                     programme
     */
    public static EtatSimulation lire(Path fichier) throws IOException {
        if (!Files.exists(fichier)) {
            throw new IOException("Fichier introuvable : " + fichier);
        }
        try (ObjectInputStream flux = new ObjectInputStream(Files.newInputStream(fichier))) {
            return (EtatSimulation) flux.readObject();
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            // Selon l'endroit où le fichier est abîmé, Java ne lève pas la même exception.
            throw new IOException("Sauvegarde illisible : fichier abîmé, ou créé avec une autre "
                    + "version du programme", e);
        }
    }
}
