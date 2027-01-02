Agora-Énergie est un simulateur de communauté énergétique locale et de marché pair-à-pair développé en Java. Il modélise les échanges d'énergie renouvelable entre prosommateurs en intégrant les contraintes physiques du réseau local et des règles de marché. L'application propose une validation progressive de la logique métier, d'abord en mode console puis via une interface graphique JavaFX.


## Compiler et lancer

Prérequis : un JDK (version fixée dans `pom.xml`, propriété `java.version`). Maven n'a pas besoin d'être installé : le Maven Wrapper (`mvnw` / `mvnw.cmd`) le télécharge au premier lancement.

| Action | Windows | macOS / Linux |
|---|---|---|
| Compiler | `mvnw.cmd compile` | `./mvnw compile` |
| Lancer les tests | `mvnw.cmd test` | `./mvnw test` |
| Tests + rapport de couverture (`target/site/jacoco/index.html`) | `mvnw.cmd verify` | `./mvnw verify` |
| Lancer l'application (console) | `mvnw.cmd exec:java` | `./mvnw exec:java` |
| Lancer l'interface JavaFX | `mvnw.cmd javafx:run` | `./mvnw javafx:run` |

## Structure

- `src/main/java` : code de l'application, un paquet par domaine (`contrats`, `equipements`, `exceptions`, `interfaces`, `marche`, `membres`, `reseau`, `sauvegarde`, `simulation`, `console`, `gui`).
- `src/test/java` : tests unitaires JUnit 5, en miroir des paquets de `src/main/java`.
