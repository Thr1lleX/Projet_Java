package console;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Où sont rangées les sauvegardes et comment elles s'appellent. */
final class FichiersSauvegarde {

    /** Dossier des sauvegardes, à côté du projet. */
    static final Path DOSSIER = Path.of("sauvegardes");
    /** Fin du nom des fichiers. */
    static final String EXTENSION = ".ser";

    private FichiersSauvegarde() {
    }

    /**
     * Transforme le nom tapé par l'utilisateur en fichier.
     *
     * @throws IllegalArgumentException si le nom contient autre chose que des lettres, des
     *                                  chiffres, des espaces, des tirets ou des soulignés
     */
    static Path fichier(Path dossier, String nom) {
        // Sans ce contrôle, un nom comme "../pom" écrirait en dehors du dossier.
        if (!nom.matches("[\\p{L}\\p{N} _-]+")) {
            throw new IllegalArgumentException(
                    "Le nom ne peut contenir que des lettres, des chiffres, des espaces, - et _");
        }
        return dossier.resolve(nom + EXTENSION);
    }

    /** @return les noms des sauvegardes du dossier, par ordre alphabétique et sans l'extension */
    static List<String> noms(Path dossier) throws IOException {
        List<String> noms = new ArrayList<>();
        if (!Files.isDirectory(dossier)) {
            return noms; // aucune sauvegarde pour l'instant
        }
        try (DirectoryStream<Path> fichiers = Files.newDirectoryStream(dossier, "*" + EXTENSION)) {
            for (Path fichier : fichiers) {
                String nom = fichier.getFileName().toString();
                noms.add(nom.substring(0, nom.length() - EXTENSION.length()));
            }
        }
        Collections.sort(noms);
        return noms;
    }
}
