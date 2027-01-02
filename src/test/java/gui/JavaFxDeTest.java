package gui;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Démarre JavaFX pour les tests et y exécute du code. */
final class JavaFxDeTest {

    private JavaFxDeTest() {
    }

    /** JavaFX ne démarre qu'une fois, alors que plusieurs classes de test s'en servent. */
    static void demarrer() {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException e) {
            // Déjà démarré par une autre classe de test.
        }
        Platform.setImplicitExit(false);
    }

    /** Exécute une tâche dans le fil de JavaFX et attend son résultat. */
    static <T> T dansJavaFx(Callable<T> tache) throws Exception {
        FutureTask<T> future = new FutureTask<>(tache);
        Platform.runLater(future);
        return future.get(20, TimeUnit.SECONDS);
    }
}
