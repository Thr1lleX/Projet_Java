# Journal de bord : AGORA-ÉNERGIE

> **Document partagé sur git avec l'équipe** (décision du 28/12). Il était personnel jusque-là.
> Il sert à deux choses : nourrir le rapport (réflexions, choix, rebondissements) et transférer le contexte à une nouvelle discussion avec une IA.
> **Qui a décidé quoi** : les décisions, erreurs et contributions des parties A, B et C du Sprint 1 sont attribuées à **Rail-âne**. Si le journal est partagé puis complété à plusieurs, chaque membre ajoute ses propres décisions sous son nom, pour que le rapport et la soutenance reflètent qui a fait quoi.
>
> Dernière mise à jour : 02/01/2027, après l'interface graphique et les extensions. Pour le rapport, commencer par la section 8, « Ce qui est nouveau depuis le 27/12 ».

## Sommaire
1. [Transfert de contexte](#1-transfert-de-contexte)
2. [Chronologie](#2-chronologie)
3. [Décisions de modélisation et physique](#3-décisions-de-modélisation-et-physique)
4. [Principes de conception (SOLID, DRY, patrons)](#4-principes-de-conception-solid-dry-patrons)
5. [Cas limites et robustesse](#5-cas-limites-et-robustesse)
6. [Erreurs, bugs et rebondissements](#6-erreurs-bugs-et-rebondissements)
7. [Qualité : tests, Javadoc, conventions](#7-qualité--tests-javadoc-conventions)
8. [Matériau pour le rapport, section par section](#8-matériau-pour-le-rapport-section-par-section)
9. [Journal des prompts : entrées à reporter](#9-journal-des-prompts--entrées-à-reporter)
10. [Questions probables en soutenance](#10-questions-probables-en-soutenance)

---

## 1. Transfert de contexte

*À coller ou à résumer en début de nouvelle discussion.*

### 1.1 Le projet
- **Sujet** : projet POO Java ENSTA 2A 2026-2027, *AGORA-ÉNERGIE*. C'est un simulateur de communauté énergétique locale avec un marché pair-à-pair entre prosommateurs. Groupes de 4. Énoncé : `Projet_POO_Java_2026-2027_AGORA-ENERGIE.pdf`.
- **Échéances** : rendu le **dimanche 3 janvier 2027 à minuit** (zip, rapport, PPTX), soutenances les **6 et 7 janvier 2027** (20 min de présentation et 10 min de questions ; chacun peut être interrogé sur tout le code).
- **Exigences clés** :
  - au moins 10 classes d'équipements et 5 interfaces (ISP) ;
  - patron Stratégie pour la tarification ;
  - une exception par cas métier ;
  - une interface console, puis une interface JavaFX **bilingue** ;
  - Javadoc complète, **couverture de tests ≥ 90 %**, SOLID et DRY, Maven ;
  - dans le rapport, un journal des prompts et une section de métacognition sur l'IA (1 à 2 pages).
- **Barème cité** : architecture POO 25 %, tests 15 %, documentation 10 %, méthode de travail (usage de Git) 10 %.
- **Dépôt** : GitHub `Thr1lleX/Projet_Java`. Architecture de référence dans `architecture_pour_IA.md` et `Architecture.odt`.

### 1.2 L'environnement technique
- **Java 27** (choix du groupe : Oracle OpenJDK 27). Java 27 n'est pas une version LTS, mais il est maintenu jusqu'à Java 28 (mars 2027).
- **Maven** avec le Maven Wrapper (`mvnw` et `mvnw.cmd`, Maven 3.9.16). Versions : JUnit 5.11.4, JaCoCo 0.8.16 (première version qui gère officiellement Java 27), JavaFX 27.0.1, maven-compiler 3.16.0, surefire 3.7.0.
- **Les commandes** : `mvnw.cmd verify` (compilation, tests et rapport JaCoCo dans `target/site/jacoco/`), `mvnw.cmd exec:java` (console), `mvnw.cmd javafx:run` (interface graphique).
- **La machine de Rail-âne** a un JDK 27 (`C:\Program Files\Java\jdk-27.0.1.1`, `JAVA_HOME` correct). Le `java` du PATH reste en version 8 : passer par `mvnw.cmd`.
- **Les fausses erreurs de l'IDE** (« import reseau cannot be resolved ») : l'extension Java n'a pas importé le projet Maven. Solution : *Java: Clean Java Language Server Workspace*. Maven, lui, compile sans problème.
- **Les fichiers non enregistrés** : Rail-âne oublie souvent d'enregistrer. Activer *File → Auto Save*.
- **Les fins de ligne** : les fichiers sont en CRLF. `.gitattributes` force LF pour `mvnw` et CRLF pour `*.cmd`.
- **Les paquets** sont en minuscules : `contrats`, `equipements`, `exceptions`, `interfaces`, `marche`, `membres`, `reseau`, `simulation`, `console`. `Main` est dans le paquet par défaut.

### 1.3 Les branches (stratégie : une branche par partie, empilées sur le Sprint 0)
| Branche | Contenu | État au 30/12 |
|---|---|---|
| `main` | Tout ce qui est fusionné | PR #1 à #12 fusionnées |
| `sprint0-fondations`, `sprint1-production`, `sprint1-stockage`, `sprint1-consommation` | Sprints 0 et 1 (Rail-âne) | Fusionnées le 28/12 |
| `RaphPrt-sprint1-reseau-marche`, `RaphPrt-marche-reseau-2` | Marché, réseau, contrats et leurs tests (RaphPrt) | Fusionnées le 28/12 |
| `mateo-simulation` | Étape de marché et bilans (Mat-rgb66) | Fusionnée le 28/12 |
| `mateo-simulation-sprint2` | Marché, indicateurs, suggestions de membres, tests et intégration (Mat-rgb66) | Branche de travail active pour le Sprint 2, destinée au push |
| `sprint2-contrat` | Boucle horaire, stockages, V2G, batterie communautaire, météo (Rail-âne) | Fusionnée le 29/12 (PR #9) |
| `sprint2-appareils` | Appareils programmables, scénario, Javadoc du projet, suppression de la borne (Rail-âne) | Fusionnée le 29/12 (PR #10) |
| `sprint2-console` | Socle de la console (Rail-âne) | Terminée, à fusionner avant de créer `console-creation` et `console-simulation` |

*Les points suivants décrivent la méthode suivie pendant le Sprint 1.*
- Une PR doit viser `sprint0-fondations` tant que celle-ci n'est pas fusionnée. GitHub la redirige vers `main` à la suppression de la branche.
- Éviter le *squash and merge* du Sprint 0. Sinon, il faut faire `git rebase --onto origin/main sprint0-fondations <branche>`.
- Le premier commit du Sprint 0 (`91b2a70`) a été remplacé par un force-push (`--force-with-lease`). GitHub garde une trace des commits orphelins (chronologie de la PR, lien direct) : c'est normal et impossible à effacer soi-même.

### 1.4 Les règles de travail de Rail-âne avec l'IA (à rappeler à toute nouvelle session)
1. **Pas de co-auteur Claude** dans les commits (aucune ligne `Co-Authored-By`).
2. **Commit et push seulement sur demande explicite de Rail-âne.**
3. **Méthode socratique pour tout choix de modélisation structurant** (pas pour la plomberie : git, Maven, configuration). L'IA pose correctement le problème et des questions, **sans donner d'indice**. Rail-âne propose sa version ; si elle est juste, l'IA valide ; sinon, elle réoriente Rail-âne par d'autres questions.
4. **Au plus 3 tours de questions par point.** Au 3e tour, l'IA donne la réponse avec sa justification.
5. **Rappels écrits directement dans les questions** : code concerné, décisions antérieures. Ça évite à Rail-âne les allers-retours.
6. **C'est Rail-âne qui code.** L'IA fournit un **guide d'implémentation détaillé** (fichier par fichier, méthode par méthode), puis relit (compilation, tests, couverture) et signale les bugs.
7. **La Javadoc est rédigée par l'IA à partir du code fonctionnel de Rail-âne**, puis **relue par Rail-âne**. L'IA signale les phrases qui décrivent ses choix, à vérifier en priorité.
8. **Les squelettes de tests sont écrits par l'IA** : les cas qui découlent directement des règles sont complets ; les cas qui demandent un calcul ont `Double.NaN` et `// TODO` en valeur attendue, avec `@Disabled`. **Rail-âne calcule les valeurs**, puis retire `@Disabled`.
9. Chaque étape donne lieu à une **entrée du journal des prompts** (section 9).

### 1.5 Ce qui est fait
- **Sprint 0** : passage à Maven et au wrapper, structure `src/main/java` et `src/test/java`, paquets en minuscules, Java 27, README avec les commandes, `.gitignore` (`target/`), `.gitattributes`.
- **Sprint 1 A (production)** : `SourceProduction` (méthode template), `PanneauSolaire`, `Eolienne`, `Hydrolienne`, `Cogeneration` (pilotable). Javadoc, 33 tests, 100 % des branches.
- **Sprint 1 B (stockage)** : `Stockage` (rendement, puissance max, cycles équivalents, usure), `Batterie` (remplace les deux anciennes classes), `VehiculeElectriqueV2G` (réserve, heure de départ, `besoinReserve()`). Javadoc, 34 tests, 100 % des branches.
- **Sprint 1 C (consommation)** : `SourceConsommation` (méthode template), `ApplianceProgrammable` (programmation de cycle, heure limite, décalage selon le prix), `PompeAChaleur`, `LaveLinge`, `ChauffeEau`. Javadoc, 47 tests, 100 % des branches.
- **Sprint 1 D (réseau, marché, contrats)**, par RaphPrt : pertes, capacité par pas de temps, réduction d'un échange trop grand, alertes, tests.
- **Sprint 2, partie énergie** : `GestionnaireCommunaute` (boucle horaire, historiques, batteries, V2G, batterie communautaire, appareils programmables), `ProfilMeteo` et `MeteoJournaliere`, contrôle de cohérence de `BilanHoraire`, `ScenarioDemonstration`.
- **Sprint 2, partie marché**, par Mat-rgb66 : `EtapeMarche`, `BilanMembre`, `ResultatMarcheHoraire`, `PolitiquePrixLimite`.
- **Sprint 2, indicateurs et intégration**, par Mat-rgb66 : `IndicateursPerformance` (autoconsommation collective, économies des acheteurs, revenus des vendeurs), `GestionnaireCommunaute.suggererMembre(TypeSuggestion)` (choix selon l’énergie disponible et la distance), tests unitaires et tests d’intégration du parcours gestionnaire → marché → bilans et indicateurs.
- **Sprint 2, socle de la console** : paquet `console` avec `Saisie` (lectures redemandées tant qu'elles sont invalides), `Session` (simulation en cours, noms des membres), `ActionMenu` (une classe par action) et `MenuPrincipal`. 23 tests. Pour ajouter une fonction : écrire une classe `ActionMenu` et l'inscrire dans `MenuPrincipal.actionsParDefaut()`.
- **Sprint 2, IHM**: réutilisation des fonctions de la console pour créer une véritable interface graphique.
- **Sprint 3, IHM**, par erte : deux langues, carnet d'ordres, flux sur la carte, panne et réparation d'un équipement, graphiques (prix, autoconsommation, batteries).
- **Sprint 3, extensions**, par RaphPrt : `OptimiseurEchange` avec trois règles (`AppariementParPrix`, `AppariementParPertes`, `AppariementParEquite`), `PrevisionEnergie` sur 24 h, paquet `sauvegarde` (sérialisation dans `sauvegardes/`, ignoré par git).
- **Sprint 3, corrections du 02/01** : la courbe d'autoconsommation utilise le même calcul que l'indicateur (`IndicateursPerformance.tauxAutoconsommation`) ; toute l'interface est traduite. Pour traduire une nouvelle phrase, ajouter une ligne `français => anglais` dans `src/main/resources/gui/anglais.txt` ; `TraductionTest` échoue si le libellé d'une action n'y est pas.
- **Javadoc de tout le projet**, et suppression de `BornedeRecharge` (section 3.15).

### 1.6 Ce qui reste à faire
*État au 02/01.*

**Sprint 2, à finir**
- **Terminés** : indicateurs de performance, suggestion de membre et tests d’intégration du marché avec les bilans produits par le gestionnaire (Mat-rgb66).
- **Corrigés le 30/12** (Mat-rgb66, PR #12) : le résidu du vendeur tient compte de l'énergie injectée, pertes comprises (`Transaction.getQuantiteInjectee()`) ; le déficit d'un membre au contrat invalide est enregistré, donc il ne compte plus comme de l'autoconsommation. Tests de non-régression à écrire.
- **Corrigé** : `suggererMembre(EXCEDENT)` ne propose plus un membre au contrat expiré.
- **Corrigé** : un contrat expiré déclenche l'alerte `CONTRAT_EN_DEFAUT` dès le dépôt des offres (`EtapeMarche`).
- Regrouper `DUREE_REFERENCE_H`, dupliquée dans `SourceProduction`, `Stockage` et `SourceConsommation` (DRY).
- `ContratExpireException` n'est plus utilisée (remplacée par `ContratInvalideException`) : à supprimer si l'équipe est d'accord.

**Décision d’équipe prise**
- **Un échange plus grand que la capacité est réduit** à la quantité transmissible restante ; s’il ne reste aucune capacité, il est rejeté. `EtapeMarcheTest` a été aligné sur cette règle.

**Décision d’équipe prise le 30/12**
- **La batterie communautaire** prend et rend l'énergie gratuitement : simplification conservée, à présenter comme une limite dans le rapport.

**Sprint 3 (15 à 23 h)** : rapport, diagrammes de classes et de composants, journal des prompts, métacognition, PPTX, répétition.

**Estimation globale faite le 26/12** : 75 à 110 h à ce moment-là, tenable à 4 (3 à 4 h par jour chacun).

### 1.7 Ce qu'il faut transmettre à l'équipe (contrats d'interface)
1. `produireEnergie`, `consommerEnergie`, `stocker` et `destocker` représentent **une heure**. C'est **le gestionnaire qui multiplie par la durée du pas** ; pour un pas d'un jour, il boucle sur les 24 heures, sinon la météo reste figée.
2. Les quantités de `stocker` et `destocker` sont exprimées **côté réseau** (énergie prise au réseau ou livrée au réseau).
3. **`GestionnaireCommunaute`** :
   - détient la ou les **batteries communautaires** ;
   - **décide** si un V2G charge ou injecte ;
   - recharge **en priorité** les véhicules sous leur réserve (`besoinReserve()`), en **anticipant** leur heure de départ (7 kW pour 20 kWh, c'est environ 3 h avant) ;
   - **propose les créneaux** de décalage aux appareils programmables (`decalerSelonPrix`).
4. **Aucune dépendance de `equipements` vers `simulation`**, pour éviter une dépendance circulaire.
5. `besoinEnergie()` ne modifie jamais l'état d'un appareil. Seuls `consommerEnergie` et `produireEnergie` le font.

### 1.8 Ce que le code couvre du sujet (comparaison du 27/12, états mis à jour le 30/12)
*Comparaison du PDF avec le squelette du Sprint 0 et les parties A, B et C.*

**Couvert**
| Exigence du sujet | État |
|---|---|
| `MembreCommunaute` (ID, position, contrat, solde, historiques, encapsulation, refus d'un solde sous un seuil), `ProsommateurResidentiel`, `ProsommateurProfessionnel` | ✅ Existait déjà |
| Au moins 10 classes dans la hiérarchie des équipements | ✅ 14 : 16 à l'origine, moins la fusion des batteries et la borne supprimée |
| 5 interfaces (`Producteur`, `Consommateur`, `Stockable`, `Negociable`, `Pilotable`) | ✅ `Negociable` est implémentée par `MembreCommunaute` |
| La production et la consommation interrogent la `ZoneReseau` | ✅ Par `getFacteursEnvironnementaux()` |
| `ZoneReseau` : capacité de transit, pertes selon la distance, conditions dynamiques, alertes de surcharge | ✅ Pertes proportionnelles à la distance, météo variable, capacité partagée par pas de temps |
| `MarcheEnergie` : carnet d'ordres et appariement | ✅ L'exécution partielle est gérée (`min(vente, achat)`, le reste demeure) |
| Tarification par le patron Stratégie (fixe, enchère, dynamique) | ✅ |
| `Transaction` avec ses 5 statuts | ✅ `REJETEE_RESEAU` en cas de surcharge, `ANNULEE` si le solde est insuffisant |
| Contrats fixe, variable et communautaire | ✅ Par héritage (`calculerFacture` redéfinie) |
| 4 exceptions métier dédiées | ✅ Offre invalide, solde insuffisant, dépassement de capacité, contrat expiré |
| Maven | ✅ Sprint 0 |

**Manquant** (c'est l'essentiel du travail restant)
| Exigence du sujet | État |
|---|---|
| `GestionnaireCommunaute` : simulation dans le temps (pas d'une heure ou d'un jour) | ✅ Fait le 29/12 |
| Indicateurs : taux d'autoconsommation collective, économies par membre et pour la communauté | ✅ `IndicateursPerformance` agrège les résultats du marché et les bilans |
| Historique des transactions et des alertes au niveau de la communauté | ✅ `getHistResultats()` : transactions, alertes et résidus de chaque heure |
| Suggestion du membre le plus adapté pour absorber un excédent ou combler un déficit (disponibilité et distance) | ✅ `suggererMembre` tient compte des résidus disponibles et de la distance |
| Interface console : créer membres et équipements, lancer des pas, passer des offres, consulter soldes et historiques | 🟡 Socle fait (menu, saisie, session) ; les actions restent à écrire |
| Interface JavaFX en temps réel, en au moins 2 langues | ✅ Français et anglais |
| Javadoc complète et couverture ≥ 90 % sur **tout** le projet | ✅ Javadoc de tout le projet ; au 30/12, 97,35 % des lignes et 95,94 % des branches |
| Analyse SonarQube ou Codacy | ❌ |

**Les écarts plus discrets**
| Écart | Où le traiter | Remarque |
|---|---|---|
| **Les types d'alertes** : l'interface graphique doit afficher *« surcharge, panne d'équipement, contrat en défaut »*, mais `TypeAlerte` ne contient que `SURCHARGE` | Partie D ou Sprint 2 | 🟡 Les deux types existent. `CONTRAT_EN_DEFAUT` est émise par le marché ; **personne ne déclenche** `PANNE_EQUIPEMENT` |
| **La surcharge** doit être *« refusée ou renégociée »* : seul le refus existe (`REJETEE_RESEAU`) | Partie D ou Sprint 2 | ✅ Le marché réduit l'échange à la capacité restante, et le rejette s'il n'en reste plus. À confirmer en équipe (section 1.6) |
| **Les alertes déclenchées par les équipements** : *« produire() et consommer() […] ajustent la production, la consommation ou le déclenchement d'alertes »* | Sprint 2 | Aujourd'hui, seule la zone crée des alertes. Attention : un équipement ne doit pas dépendre de `simulation` |
| **Le contrat expiré** : l'exception existe, mais il reste à vérifier qu'elle est levée dans le parcours d'une transaction | Partie D (tests) | |
| **`BatterieDomestique`** est nommée explicitement dans le sujet, mais on l'a fusionnée dans `Batterie` | Rapport | **À justifier explicitement**, sinon le correcteur pourrait croire à un oubli : comportement identique, appartenance portée par le détenteur |
| **Les questions de conception citées par le sujet** (*« comment gérer une transaction partiellement exécutée ? comment répartir l'énergie quand la demande dépasse l'offre ? »*) | Rapport et Sprint 2 | La première est traitée par le marché existant ; la seconde se pose dans le gestionnaire |

**Ce qui va au-delà du sujet** (à valoriser dans la section imposée *« nouvelles fonctionnalités ajoutées au cahier des charges de base »*)
- **Des équipements non demandés** : `Hydrolienne` (marée), `Cogeneration` (pilotable), `PompeAChaleur`, `ChauffeEau`, `LaveLinge` (le sujet ne les cite qu'en exemple).
- **Des modèles plus riches que le « modèle simplifié » demandé** :
  - éolienne : montée cubique et vitesse de coupure ;
  - hydrolienne : marée semi-diurne et production dans les deux sens ;
  - batteries : rendement à la charge et à la décharge, puissance maximale, cycles équivalents, usure avec garde-fou ;
  - V2G : réserve minimale, heure de départ, `besoinReserve()` pour la priorité de recharge ;
  - appareils programmables : heure limite fixée par cycle, décalage proposé par le gestionnaire ;
  - PAC : déperditions du logement et COP avec plancher ;
  - chauffe-eau : pertes de Newton, soutirage, réchauffe plafonnée.
- **Une simulation plus fine** : batterie communautaire répartie au prorata, V2G piloté selon les besoins du membre, météo journalière, choix de l'heure la moins chère, bilan énergétique contrôlé à chaque heure.
- **Une couverture de 100 % des branches** sur les 13 classes d'équipements traitées.
- **Les cinq bonus du sujet** : optimiseur d'échange, prévisions, sauvegarde, graphiques, simulation d'une panne. Limites : la panne se déclenche à la main, seulement depuis l'interface graphique, et pas sur la batterie du quartier.

### 1.9 Organisation du rapport (décidée le 27/12)
- **Les sections imposées** : page de garde avec l'équipe, cahier des charges, nouvelles fonctionnalités ajoutées au cahier des charges de base, architecture logicielle (diagramme de composants et diagramme de classes), garanties de qualité (tests, couverture, éventuels algorithmes d'optimisation), méthode de travail (planning, répartition des responsabilités), journal des prompts, section de métacognition (1 à 2 pages, **collective**).
- **La règle de rédaction** : le sujet interdit un rapport rédigé par l'IA sans relecture critique.
  - Les sections **factuelles** (cahier des charges, nouvelles fonctionnalités, modèles, tests) sont rédigées par l'IA à partir de ce journal, puis relues et réécrites par Rail-âne.
  - La **métacognition**, c'est Rail-âne qui l'écrit (la section 8 fournit la matière), puis l'IA relit. Sa partie devra être fusionnée avec celle des autres membres.
- **Le rapport se fait dans une nouvelle discussion**, en parallèle de la partie D :
  - la discussion d'origine a déjà été résumée une fois, et ce journal a été conçu pour le transfert ;
  - la mémoire de projet de l'IA est chargée automatiquement et pointe vers ce journal ;
  - **la session du rapport ne change jamais de branche** (deux sessions partagent le même dossier). Elle lit les autres branches avec `git show <branche>:<chemin>`.
- **Le message de départ proposé** : *« Lis `journal_de_bord.md` et le PDF du sujet. On commence le rapport. Tu rédiges les sections factuelles à partir du journal, je relis ; la métacognition, c'est moi qui l'écris. Ne change jamais de branche, ne lis les autres branches qu'avec `git show`. »*
- **À décider en équipe** : le format du rapport (Word, LaTeX, Google Docs…), puisqu'il sera écrit à plusieurs.

---

## 2. Chronologie

### 26/12 : découverte et Sprint 0
- **Lecture du sujet et état des lieux** :
  - le noyau métier (marché, contrats, membres) était déjà solide ;
  - les 16 classes d'équipements n'étaient que des squelettes (`UnsupportedOperationException("TODO")`) ;
  - la simulation était quasi vide ;
  - il n'y avait ni Maven ni tests ;
  - deux défauts : des paquets en majuscules (contraire à la convention Java) et `package simulation;` dans un dossier `Simulation` (compilation impossible) ;
  - tout le code était arrivé en un seul commit, ce qui est un point faible pour le critère « méthode de travail ».
- **Plan en 5 sprints**, avec des règles d'IA responsable : l'équipe décide et l'IA vient ensuite ; usages autorisés (squelettes de tests à partir de *notre* spécification, Javadoc à partir de code fonctionnel, refactorisation, débogage) ; tout tracer dans le journal des prompts ; relecture croisée.
- **Sprint 0** :
  - déplacements avec `git mv`, pour garder l'historique ;
  - renommage des paquets en minuscules ;
  - `pom.xml`, wrapper téléchargé depuis Maven Central (somme de contrôle vérifiée et scripts relus avant intégration) ;
  - `Main` réécrit : le modèle IntelliJ utilisait `void main()` et `IO.println`, propres aux versions récentes ;
  - rebondissement : `sed` avait converti les fins de ligne CRLF en LF, ce qui transformait chaque fichier en changement complet ; elles ont été restaurées pour que le diff ne montre que les lignes `package` et `import`.
- **Question : comment cette branche devient-elle la principale ?** On ne remplace pas `main`, on **fusionne** par une PR (une avance rapide ici). Changer la branche par défaut sur GitHub serait source de confusion.
- **Branches empilées** : pour avancer sans attendre la validation de la PR du Sprint 0, les branches du Sprint 1 partent de `sprint0-fondations`.
- **Java 27** : vérification que JaCoCo et JavaFX le gèrent (JaCoCo 0.8.16 minimum). Maven 3.9.9 affichait des avertissements de la JVM sous Java 27, d'où le passage à 3.9.16. Le commit du Sprint 0 a été **réécrit** (amend et force-push) pour n'en garder qu'un.

### 26/12 : Sprint 1 A, production
- 5 décisions initiales : unité de temps, structure commune, montée de l'éolienne, hydrolienne, cogénération (détail en 3.1 à 3.6).
- **Mise en place des règles socratiques**, puis de la limite des 3 tours, puis des rappels écrits dans les questions.
- **Rebondissements** :
  - Rail-âne pensait passer `puissanceNominale` en paramètre, alors que le getter `public` suffit ;
  - Rail-âne ne savait pas d'où venait l'heure (réponse : l'instant est transmis de méthode en méthode) ;
  - Rail-âne voulait multiplier par la durée du pas dans `produireEnergie`, ce qui aurait fait une double multiplication avec le gestionnaire ;
  - Rail-âne croyait qu'une cogénération désactivée pouvait produire de la chaleur seule ou de l'électricité seule (réponse : un moteur arrêté ne produit rien).
- **Bugs de la première version** : voir section 6 (accès `private`, faux `actif` dans le panneau, montée non continue, remise à zéro de l'hydrolienne à minuit, demi-période, réactivation de la cogénération).
- Javadoc rédigée par l'IA et relue ; tests complétés (5 valeurs calculées, toutes justes) ; commit `dd583b1`.

### 26/12 : Sprint 1 B, stockage et V2G
- Estimation de la charge restante (section 1.6).
- Décisions : cycles équivalents, exception sur une quantité négative, puissance maximale, rendement à la charge et à la décharge, quantités côté réseau, batterie unique, réserve et heure de départ (détail en 3.7 à 3.9).
- **Bugs** : getters supprimés, boucle infinie quand la capacité effective est nulle, bornes appliquées à la variation au lieu du résultat, cycles comptés avec l'énergie côté réseau.
- **Tests** : 2 valeurs fausses de Rail-âne (une copiée du test précédent, une avec le mauvais taux de dégradation), donc build en échec, puis corrigées. Commit `ce8948b`.

### 27/12 : Sprint 1 C, consommation
- 9 questions de départ, résolues en 3 à 4 tours (détail en 3.10 à 3.15).
- **Rebondissements** :
  - « le besoin est constant », alors qu'il dépend de l'état ;
  - « décaler indéfiniment », corrigé par Rail-âne sans aide : la limite est la fin de la plage ;
  - borne du plafonnement : Rail-âne a proposé le maximum du besoin, la réponse est `puissanceConsommee` ;
  - erreur de signe sur le COP (6,7 au lieu de −0,7) ;
  - formules du chauffe-eau et de la PAC obtenues **avec l'aide d'une IA**, puis discutées et justifiées physiquement (à tracer dans le journal des prompts).
- **Bugs de la première version** : signature de `besoinEnergie` différente de celle de l'interface, `extends` manquant, `kLogement` jamais affecté, validations inversées (toutes les PAC réelles refusées), constante redéclarée, besoin de la PAC qui démarrait l'appareil, besoin du lave-linge égal au cycle entier, heure limite figée à la construction.
- Javadoc rédigée par l'IA et relue (au passage, une erreur d'encodage des accents a été corrigée). 47 tests, 10 valeurs calculées par Rail-âne, **toutes justes du premier coup**.

### 28/12 : fusions et partage du Sprint 2
- Fusion des quatre PR de Rail-âne, puis du marché et du réseau (RaphPrt), puis de l'étape de marché (Mat-rgb66).
- **Partage de la simulation à deux** : Rail-âne fait la partie énergie, Mat-rgb66 le marché et les indicateurs. Le point de contact est un contrat simple : `BilanHoraire` → `EtapeMarche.executer` → `ResultatMarcheHoraire`. Chacun peut avancer sans attendre l'autre.
- **Incident** : un envoi de fichiers par le site de GitHub (« Add files via upload ») a écrasé `MarcheEnergie` sur `main`. Corrigé par la PR #8.

### 29/12 : Sprint 2, partie énergie
- Dans l'ordre : structure du gestionnaire et historiques, contrôle de cohérence du bilan, boucle horaire, batteries domestiques, V2G, batterie communautaire, météo, appareils programmables, scénario de démonstration. Détail en 3.16 à 3.22.
- **Changement de méthode** : au milieu de la journée, Rail-âne a demandé d'accélérer. Jusqu'au V2G, les choix sont passés par des questions. Ensuite (batterie communautaire, météo, appareils programmables), l'IA a proposé les règles avec leur justification, et Rail-âne les a codées.
- PR #9 fusionnée dans l'après-midi.
- Suppression de `BornedeRecharge` (section 3.15) et Javadoc de tout le projet.

---

## 3. Décisions de modélisation et physique

### 3.1 L'unité de temps (décision « 1a »)
- **Le problème** : `produireEnergie(instant)` doit renvoyer des **kWh** (une énergie), mais rien ne lui donne la **durée** du pas, alors que E = P × Δt.
- **Les options** : (a) renvoyer l'énergie sur **une heure**, et le gestionnaire multiplie ; (b) lire la durée dans une horloge globale ; (c) ajouter un paramètre de durée, ce qui change la signature imposée.
- **Le choix** : (a). La signature du sujet est respectée, et un pas d'un jour **doit** de toute façon être découpé en heures, sinon la météo (soleil, vent, température) resterait figée 24 h.
- **Dans le code** : une constante nommée `DUREE_REFERENCE_H = 1.0` plutôt qu'un calcul invisible. Le résultat a la même valeur numérique, mais l'unité est explicite.
- **Erreur évitée** : multiplier aussi par la durée du pas dans `produireEnergie` aurait fait une **double multiplication** avec le gestionnaire.
- **Dette** : la constante est dupliquée dans 3 classes, à regrouper dans `Equipement` après les fusions.

### 3.2 La méthode template de la production
- **Le problème** : toutes les sources font la même chose (calculer une puissance, la plafonner, la convertir en énergie). Sans mise en commun, on duplique le code et on risque d'oublier une étape.
- **La solution** : `produireEnergie` est `public final` dans `SourceProduction` et appelle `protected abstract double puissanceKw(LocalDateTime instant)`.
- **L'ordre** : appel, puis plafonnement dans `[0, capaciteProduction()]`, puis × `DUREE_REFERENCE_H`.
  - On plafonne **avant** de multiplier, parce que `capaciteProduction()` est une **puissance** (kW). Comparer une énergie à une puissance n'a pas de sens, et le seuillage deviendrait faux si la durée n'était plus d'une heure.
  - **Borne basse à 0** : on renvoie 0 plutôt que de lever une exception, parce que les calculs en `double` produisent de minuscules négatifs par arrondi (par exemple `-1e-16` sur une sinusoïde qui passe par zéro). Ce n'est pas un bug qui mérite d'arrêter la simulation.
- **Pourquoi `final`** : une sous-classe ne peut pas contourner le plafonnement ni l'appel de la méthode abstraite. Le contrat est garanti pour toute la simulation.
- **Pourquoi l'instant est un paramètre de la méthode abstraite** : `produireEnergie(instant)` le **transmet**. L'hydrolienne s'en sert pour la marée ; le panneau et l'éolienne l'ignorent et lisent la météo par `getFacteursEnvironnementaux()`, qui interroge la `ZoneReseau` (exigence du sujet).
- **Pourquoi le test « actif » n'est pas dans la classe mère** : seule la cogénération est pilotable. Mettre ce cas particulier dans `SourceProduction` irait contre le principe ouvert/fermé (OCP).

### 3.3 Le panneau solaire
- `P (kW) = ensoleillement (W/m²) × surface (m²) × rendement / 1000`, plafonnée par la classe mère à `puissanceNominale` (sa **puissance crête**).
- **Le rôle des 3 paramètres** : surface et rendement donnent la puissance physique ; la puissance nominale est la limite de l'installation (l'onduleur).
- La nuit, l'ensoleillement vaut 0, donc pas besoin d'état actif ou inactif. Rail-âne en avait ajouté un par erreur ; il a été supprimé.
- **Valeurs de test** : 500 W/m², 10 m² et un rendement de 0,2 donnent 1 kWh. 1000 W/m², 40 m² et 0,2 donnent 8 kW, plafonnés à 5.

### 3.4 L'éolienne
- **La physique** : la puissance du vent qui traverse le rotor vaut **P = ½ ρ S v³**, avec ρ la masse volumique de l'air et S la surface balayée. La puissance varie donc comme le **cube** de la vitesse ; une éolienne n'en récupère qu'une fraction, au plus 59 % (limite de Betz).
- **Les plages** :

| Vent v | Puissance |
|---|---|
| `v < ventMin` (vitesse de démarrage) | 0 |
| `ventMin ≤ v < ventNominal` | `Pn × ((v − ventMin)/(ventNominal − ventMin))³` |
| `ventNominal ≤ v < ventMax` | `Pn` (régulation) |
| `v ≥ ventMax` (vitesse de coupure) | 0 (mise en sécurité) |

- **Le choix d'une montée cubique** plutôt que linéaire : plus réaliste pour la même difficulté de code.
- **La continuité** : il faut f(ventMin) = 0 et f(ventNominal) = 1. **La première formule de Rail-âne** `(v/ventNominal)³` donnait un **saut** à ventMin (0 juste en dessous, environ 1,6 % de Pn juste au-dessus pour ventMin = 3 et ventNominal = 12).
- **Le cas limite v = ventMax** : l'intuition de Rail-âne était que l'éolienne s'arrête, et c'est juste. La vitesse de coupure est un seuil de sécurité.
- **La qualité** : des conditions redondantes (`v >= ventMin`, puis `ventNominal <= v` dans les `else if`) étaient toujours vraies, donc des branches impossibles à couvrir. Elles ont été supprimées, ce qui donne 100 % des branches.
- **Valeur de test** : v = 7,5, ventMin = 3, ventNominal = 12 donnent un ratio de 4,5 / 9 = 0,5, et 100 × 0,5³ = 12,5 kW.

### 3.5 L'hydrolienne
- **Le choix** : simuler la marée à partir de l'heure, plutôt que d'ajouter un courant marin à `ConditionsEnvironnementales`. Ça évite un conflit avec la partie D, et la marée est réellement prévisible.
- **La physique** :
  - marée **semi-diurne** de période T ≈ **12,42 h** (12 h 25, l'onde lunaire principale) ;
  - vitesse du courant ∝ sin(2πt/T) ;
  - puissance d'une turbine ∝ **v³**, comme pour l'éolienne : c'est la même loi, P = ½ ρ S v³, avec la masse volumique de l'eau.
- **La formule** : `P = Pn × |sin(2π t / T)|³`, où t (en heures) est compté **en continu depuis une date de référence** (`2026-01-01T00:00`).
- **Rebondissement 1** : la première version utilisait `getHour()` et `getMinute()`, qui **reviennent à zéro à minuit**. Une marée ne se remet pas à zéro chaque jour. D'où le temps continu avec `Duration.between(REFERENCE, instant)`.
- **Rebondissement 2** : `max(0, sin)` ne produisait que pendant une demi-période. Or quand le sinus est négatif, l'eau **coule dans l'autre sens** (reflux) et la turbine produit aussi. D'où la **valeur absolue**.
- **Les étales** (sin = 0) : production nulle au moment de l'inversion du courant.
- **Valeurs de test** : le pic arrive à T/4 = 3,105 h = **11 178 s** ; une demi-période vaut 6,21 h = **22 356 s**, avec la même production au pic inverse.
- **Les constantes** (`REFERENCE`, `PERIODE_MAREE_H`) sont `private static final`. Rail-âne avait d'abord écrit des attributs d'instance sans modificateur, une régression corrigée.

### 3.6 La cogénération
- **Définition** : elle brûle un combustible (gaz, biomasse) dans un moteur ou une turbine et produit **en même temps** électricité et chaleur. On en trouve dans les copropriétés et les hôpitaux. Elle ne dépend pas de la météo, elle est donc **pilotable** par nature.
- **Le choix** : `Cogeneration implements Pilotable`. Elle produit `Pn` quand elle est active, 0 sinon.
- **Erreur de Rail-âne** : « désactivée, elle peut produire seulement de la chaleur ou seulement de l'électricité ». Non : moteur arrêté, plus de combustible brûlé, **rien** n'est produit. Et la méthode renvoie une puissance **électrique**, puisqu'elle sert au marché.
- **Inactive à la création** : c'est un choix défendable, on démarre une installation volontairement.
- **`reprogrammer(instant)`** = un **démarrage programmé**.
- **Bug** : après le démarrage, `instantProgramme` restait renseigné, donc après un `desactiver()`, la cogénération **se réactivait aussitôt**. Correction : le **déclenchement est unique** (`instantProgramme = null` après le démarrage).
- **Effet de bord documenté** : le démarrage est détecté dans `puissanceKw`. Tant que `produireEnergie` n'a pas été appelée après l'instant programmé, `estActif()` renvoie encore `false`.
- **Choix confirmés à la relecture de la Javadoc** : `desactiver()` laisse une programmation en attente, et une nouvelle programmation remplace l'ancienne.

### 3.7 Le stockage (`Stockage`)
- **Une quantité négative** : on lève une **exception**. Rail-âne avait aussi proposé « prendre l'opposé », idée écartée : `stocker(-5)` deviendrait `stocker(5)` et **chargerait** la batterie alors que l'appelant, par erreur, voulait sans doute la décharger. On **masquerait** le bug.
- **La limite par heure** : une **puissance maximale** en kW (la vitesse de charge et de décharge ; le « C-rate » d'une batterie). En un appel d'une heure, on échange au plus `puissanceMax × 1 h`. **Une seule** puissance maximale pour la charge et la décharge, puisque les distinguer n'apporte rien au projet.
- **Le rendement** : une batterie chauffe à la charge **et** à la décharge (effet Joule, résistance interne), il s'applique donc **dans les deux sens**. Un seul rendement r ∈ ]0 ; 1]. Le **rendement aller-retour** vaut alors r², par exemple 0,9 × 0,9 = 0,81.
- **Côté réseau ou côté batterie ?** Les quantités sont exprimées **côté réseau**, puisque c'est l'énergie que le gestionnaire **facture** et **équilibre**.
  - `stocker(q)` : on prend `q` au réseau, la batterie gagne `q × r`. Acceptée = `min(q, Pmax × 1 h, (capEff − etat) / r)`.
  - `destocker(q)` : pour livrer `q` au réseau, la batterie perd `q / r`. Livrable au plus = `etat × r`. Livrée = `min(q, Pmax × 1 h, etat × r)`.
- **Les cycles** : on compte des **cycles équivalents complets**, comme le font les fabricants. Seule l'énergie **déchargée** est cumulée ; à chaque fois que le cumul atteint 100 %, un cycle de plus (deux demi-décharges valent un cycle).
  - Les 100 % se calculent sur la capacité **effective**, pas la capacité nominale.
  - On cumule l'énergie **sortie de la batterie** (`livrée / r`), pas celle reçue par le réseau. Rail-âne avait d'abord cumulé `livrée`. Exemple : 8 kWh livrés avec r = 0,8, c'est **10 kWh** qui usent la batterie.
- **L'usure** : `capaciteEffective = capacite × max(0, 1 − tauxDegradation × nbCycles)`, un modèle linéaire.
  - Si la capacité effective passe **sous** l'état de charge, on ramène l'état de charge à la capacité effective : l'énergie en trop est perdue avec l'usure. Sinon, le setter aurait levé une exception (exemple : 9,95 kWh dans une batterie qui tombe à 9,9).
  - **Garde-fou** : si la capacité effective vaut 0 (batterie hors d'usage), la boucle de comptage ne doit pas tourner indéfiniment. La condition `capEff > 0` fait partie du `while`.
- **Les arrondis** : `etat × r / r` ne redonne pas exactement `etat` en `double`. On borne donc le **résultat**, `etat = min(etat + …, capEff)` et `etat = max(0, etat − …)`, et non la variation. La première version de Rail-âne bornait la variation, ce qui ne protégeait de rien.

### 3.8 Les batteries
- `BatterieDomestique` et `BatterieCommunautaire` étaient **identiques** : du code dupliqué, contraire au principe DRY.
- **Ce qui les distingue** : l'**appartenance** et le **droit d'utilisation**. Une batterie domestique ne sert qu'à son ménage ; une batterie communautaire sert à tous.
- **Où se lit l'appartenance ?** Dans `MembreCommunaute.equipements`, qui existe déjà. La batterie n'a donc **pas** à connaître son propriétaire.
- **La décision** : **une seule classe concrète `Batterie`**. Une batterie domestique est une `Batterie` dans la liste d'un membre ; la batterie communautaire est détenue par **`GestionnaireCommunaute`**.
- **À retenir pour la soutenance** : un comportement identique donne une seule classe, et l'appartenance est portée par celui qui **détient** l'objet. La hiérarchie compte encore plus de 10 classes d'équipements.

### 3.9 Le véhicule électrique V2G
- **Injecter** : renvoyer l'électricité de la batterie de la voiture vers le réseau local, pour la vendre à un voisin. La voiture garée devient une petite centrale (*Vehicle-to-Grid*).
- **`actif`** = la voiture est **branchée**. Sur l'autoroute, elle ne peut ni charger ni injecter.
- **La réserve minimale** (`reserveMin`, en kWh) : au moins l'énergie d'un aller-retour entre le domicile et le travail, fixée par le propriétaire. L'injection ne descend **jamais** sous ce niveau : on injecte `destocker(max(0, etat − reserveMin) × r)`, la conversion côté réseau se faisant avec le rendement.
- **`capaciteProduction()`** = la **puissance maximale** de décharge. La première idée de Rail-âne, une « puissance moyenne en utilisation », était fausse : l'interface demande la capacité **maximale**, celle que le gestionnaire peut demander au plus.
- **Charger et injecter pendant la même heure** : jamais.
- **Qui décide ?** **`GestionnaireCommunaute`**, le seul à connaître les prix et les besoins de tous. Le véhicule **expose** ce qu'il peut faire et ne décide rien (SRP).
- **`instantProgramme`** = **l'heure de départ prévue**. Rail-âne a préféré ce sens à celui d'un « branchement programmé ».
  - Ce qu'elle apporte de plus que la règle « jamais sous la réserve » : une voiture **rentrée sous sa réserve** doit être **rechargée au moins jusqu'à la réserve** avant de repartir.
  - À l'heure de départ, la voiture est **débranchée** : `actif = false` et `instantProgramme = null` (déclenchement unique, comme pour la cogénération). Cette vérification est écrite une seule fois, dans la méthode privée `verifierDepart(instant)`, appelée par la charge et par l'injection (DRY).
  - **`besoinReserve()`** = `max(0, (reserveMin − etat) / r)` : l'information qui permet au gestionnaire de **prioriser** ce véhicule.
  - **L'anticipation** est le travail du gestionnaire : avec 7 kW et 20 kWh à récupérer, il faut commencer environ 3 h avant le départ.
- **`besoinEnergie()`** est exprimé côté réseau : `max(0, (capEff − etat) / r)`. Le code d'origine raisonnait côté batterie.
- **Le cas limite documenté** : si l'usure fait passer la capacité effective **sous** la réserve, celle-ci devient inatteignable.
- **L'effet de bord documenté** : le départ n'est détecté qu'à l'appel de `produireEnergie` ou de `consommerEnergie`.

### 3.10 La méthode template de la consommation
- **`besoinEnergie()` et `consommerEnergie(instant)`** : le besoin, c'est ce qui n'est **pas encore** consommé ; `consommerEnergie` le **consomme** effectivement et fait avancer l'état.
- **Erreur de Rail-âne** : « le besoin est constant ». Non : il dépend de **l'état** de l'appareil (un cycle en cours ou terminé, la température du ballon, l'état de charge du V2G). C'est pour ça qu'il ne prend pas d'instant.
- **Les étapes communes** : appel de `puissanceKwConso(instant)`, plafonnement dans `[0, puissanceConsommee]`, puis × `DUREE_REFERENCE_H`. La méthode est `public final`.
  - **La borne haute** : Rail-âne a proposé le « maximum du besoin » ; la réponse est **`puissanceConsommee`**, puisqu'un appareil ne peut pas tirer plus que sa puissance. C'est l'équivalent de `puissanceNominale` en production.
  - **La vérification « actif » n'est pas commune**, puisque tous les consommateurs ne sont pas pilotables. Rail-âne l'a trouvé sans aide.
- **Le piège propre à la consommation** : la méthode abstraite **met à jour l'état** (temps écoulé, température), mais le plafonnement a lieu **après**, dans la classe mère. Chaque sous-classe doit donc respecter elle-même `puissanceConsommee` en mettant son état à jour. C'est documenté comme un **contrat** dans la Javadoc.
- **La séparation commande et requête** : `besoinEnergie()` n'appelle jamais `puissanceKwConso` et ne modifie rien.

### 3.11 Les appareils programmables (`ApplianceProgrammable`)
- `actif` = l'appareil est en fonctionnement ; `instantProgramme` = l'instant où il démarre.
- **Qui connaît les prix futurs ?** Le **gestionnaire**, aucun appareil.
- **Le sens de l'appel** : Rail-âne a d'abord proposé que l'appareil appelle le gestionnaire. Ce serait une **dépendance circulaire** (`equipements` vers `simulation` vers `equipements`), donc c'est le gestionnaire qui appelle l'appareil. `decalerSelonPrix(prixCourant, seuilPrix, creneauPropose)` sert seulement à **conditionner** une reprogrammation à un prix : l'appareil vérifie le seuil et ses contraintes, puis appelle `reprogrammer`.
- **La limite du décalage** : Rail-âne a d'abord dit qu'on pouvait décaler indéfiniment, puis a relevé sa propre contradiction (« l'utilisateur veut une plage »). La fin de la plage est l'**heure limite de démarrage**, et non l'heure de fin du cycle.
- **L'heure limite est fixée à chaque lancement de cycle** : `programmerCycle(debutSouhaite, heureLimite)`. La première version la fixait **dans le constructeur** ; dès le lendemain, plus aucun décalage n'aurait été possible.
  - Refus d'un argument `null` et d'une heure limite avant le début souhaité.
  - L'heure limite est effacée au démarrage effectif, en même temps que `instantProgramme`.
  - Sans heure limite, `decalerSelonPrix` renvoie `false` : sans contrainte donnée par l'utilisateur, on ne décale pas, par prudence.
- **Une limite documentée** : `reprogrammer()`, imposée par `Pilotable`, ne vérifie **pas** l'heure limite ; seule `decalerSelonPrix` la vérifie.

### 3.12 Le lave-linge
- **Le modèle** : une durée de cycle, un temps écoulé, et une puissance constante pendant le cycle (approximation, puisque chauffe, lavage et essorage ne consomment pas la même chose).
- **Le découpage horaire** : fraction = `min(1, durée − écoulé)`. Un cycle de 1 h 30 donne **2 appels** : une heure pleine, puis une demi-heure qui consomme moitié moins. À la fin, l'appareil s'arrête et le temps écoulé repasse à zéro.
- **Le besoin** = l'énergie pour **finir** le cycle : `P × (durée − écoulé)`, ou 0 sans cycle.
  - **Erreur de Rail-âne** : pour un cycle de 2 h à 2 kW, après 1 h, la réponse donnée a été « 1 kW ». **Deux erreurs** : l'**unité** (le besoin est une énergie en kWh) et la **valeur** (il reste 1 h × 2 kW = **2 kWh**). Le code renvoyait 4 kWh, le cycle entier.
  - Un cycle programmé mais pas encore démarré compte pour un cycle complet (temps écoulé à 0).
- **La pause** : un `desactiver()` en cours de cycle met le cycle **en pause**, puisque le temps écoulé est conservé. C'est un comportement implicite du code, documenté.
- **Une simplification** : l'attribut `cycleEnCours` était redondant avec `estActif()` et laissait un cas faux (activé manuellement, besoin nul). Il a été supprimé.

### 3.13 Le chauffe-eau (thermique)
- **Ce qu'il consomme quand l'eau est déjà chaude** : seulement de quoi **compenser les pertes** (le maintien en température).
- **Les deux phénomènes qui refroidissent le ballon** :
  1. **Les pertes thermiques (loi de Newton)** : le flux est proportionnel à l'écart avec l'ambiance, donc sur une heure `T −= k × (T − T_ambiante)`. Un ballon à 60 °C dans un garage à 15 °C refroidit plus vite qu'un ballon à 20 °C dans la même pièce. Il faut 2 paramètres : `k` (sans unité, par heure) et `T_ambiante`.
  2. **Le soutirage (bilan d'énergie de mélange)** : on retire `V_u` litres d'eau chaude, remplacés par `V_u` litres d'eau froide. En écrivant la conservation de l'énergie sur le ballon (sans pertes, même c), `V_b × T' = (V_b − V_u) × T + V_u × T_froide`, d'où `T' = T − (V_u / V_b) × (T − T_froide)`.
- **De la température à l'énergie (capacité thermique massique)** : `E = m × c × ΔT`, avec c ≈ 4186 J/(kg·K) et 1 L d'eau ≈ 1 kg. Donc 4186 J/(L·K) / 3600 ≈ **1,163 Wh/(L·K)**. Il faut ensuite diviser par 1000 pour passer des Wh aux kWh.
- **L'ordre dans une heure** : pertes, soutirage, puis réchauffe si l'appareil est actif. L'énergie de réchauffe vaut `V_b × 1,163 × (T_consigne − T) / 1000`, **plafonnée à `puissanceConsommee × 1 h`**.
- **L'état conservé** : la température du ballon. S'il ne peut pas tout réchauffer en une heure, il **garde la température atteinte** et continue l'heure suivante.
- **Les pertes et le soutirage s'appliquent même quand l'appareil est arrêté**, ce qui est physique.
- **`T_ambiante`** est un paramètre propre (un garage, une cave) et non la température extérieure de la zone. Le ballon est généralement à l'intérieur.
- **Les validations** : `volumeBallon > 0` (on divise par lui), `k ∈ [0, 1]` et `0 ≤ V_u ≤ V_b`.
  - **Pourquoi k ≤ 1** : avec ce schéma explicite, k > 1 ferait passer la température **au-delà** de l'ambiance, ce qui est non physique. Avec k < 0, le ballon se réchaufferait tout seul.
  - **Pourquoi V_u ≤ V_b** : on ne peut pas soutirer plus que le volume du ballon par heure dans ce modèle.
- **Les approximations assumées** : phénomènes appliqués l'un après l'autre (schéma explicite, pas simultané), température homogène (pas de stratification), soutirage moyen constant.
- **Le besoin** = l'énergie pour revenir à la consigne, que l'appareil soit actif ou non. Il ne tient pas compte de l'heure à venir.
- **Valeurs de test** (200 L, consigne à 60 °C, eau froide à 10 °C, pièce à 20 °C) :
  - pertes seules avec k = 0,1 : T = 56 °C, besoin = 200 × 1,163 × 4 / 1000 = **0,9304 kWh** ;
  - soutirage seul de 20 L/h : T = 55 °C, besoin = **1,163 kWh** ;
  - gros soutirage de 100 L/h : T = 35 °C, besoin de 5,815 kWh, plafonné à 2, reste **3,815 kWh**.

### 3.14 La pompe à chaleur (thermique)
- **Le besoin thermique du logement** : `P_th = K × max(0, T_consigne − T_ext)`. Formule obtenue avec une IA, puis expliquée :
  - les pertes à travers une paroi suivent la loi de conduction de **Fourier**, `Φ = U × S × ΔT` (U est le coefficient de transmission, S la surface) ;
  - en sommant toutes les parois et le renouvellement d'air, on obtient le **coefficient de déperdition** K du logement (en W/K, ici en kW/K) ;
  - en **régime établi**, pour tenir la consigne, le chauffage **compense exactement** ces pertes ;
  - le `max(0, …)` signifie qu'il ne faut aucun chauffage quand il fait plus chaud dehors que la consigne.
- **Le COP (coefficient de performance)** = chaleur restituée / électricité consommée. Une PAC « pompe » la chaleur de l'air extérieur, d'où un COP > 1, typiquement 3 à 4.
  - **En réalité**, le COP baisse quand l'écart de température augmente. La borne théorique de Carnot est `COP_max = T_chaud / (T_chaud − T_froid)`, en kelvins.
  - **Le modèle linéaire** : `COP = COP_ref + a × (T_ext − T_ref)`.
  - **Erreur de calcul de Rail-âne** : à −30 °C (avec COP_ref = 3 à 7 °C et a = 0,1), Rail-âne a trouvé 6,7 au lieu de **−0,7**, en perdant le signe de (T_ext − T_ref). Avec un COP négatif, la PAC « produirait de l'électricité en chauffant ».
  - **La correction par morceaux** : `COP = max(1, …)`. Par grand froid, la PAC se comporte comme un **radiateur électrique** (1 kWh d'électricité donne 1 kWh de chaleur par effet Joule, c'est la résistance d'appoint).
- **`P_élec = P_th / COP`**, plafonnée à `puissanceConsommee` par la classe mère. Pas de piège ici, puisque la PAC n'a pas d'état.
- **Le besoin de la PAC** :
  - la première version appelait `puissanceKwConso(instant)`, qui **déclenche le démarrage programmé** : demander le besoin modifiait l'état. Avec la bonne signature, sans instant, ce n'est plus possible, et le calcul est factorisé dans des méthodes **privées** (`puissanceThermique()` et `cop()`) ;
  - une PAC arrêtée a un besoin nul ; une PAC programmée mais pas encore démarrée aussi (choix assumé et documenté, différent du lave-linge) ;
  - le besoin n'est **pas plafonné**, contrairement à la consommation.
- **Les limites** : pas d'inertie thermique du logement (la consigne est supposée tenue à chaque heure), et une température extérieure supposée constante sur l'heure.
- **Valeurs de test** (K = 0,15 kW/K, consigne à 20 °C) : à 7 °C, P_th = 1,95 et COP = 3, soit **0,65 kWh** ; à −30 °C, P_th = 7,5 et COP = 1, soit **7,5 kWh**.

### 3.15 La borne de recharge (supprimée le 29/12)
**La classe `BornedeRecharge` n'existe plus.** Le raisonnement est gardé ici, car il a sa place dans le rapport.

- **Première idée** : la classer parmi les consommateurs, puisqu'elle tire du courant. C'était un **double comptage** : la recharge est déjà comptée par le véhicule.
- **Deuxième idée** : la placer directement sous `Equipement`. Elle transmet l'énergie et limite la puissance à `min(borne, véhicule)`, sans rien consommer.
- **Pourquoi elle a été supprimée** : en écrivant le pilotage du V2G, on a constaté qu'elle n'apportait plus rien.
  - `VehiculeElectriqueV2G` a déjà une puissance maximale, qui joue le rôle du `min(borne, véhicule)`.
  - Il gère déjà le branchement avec `activer()` et `desactiver()`.
  - La classe n'avait ni logique ni test, et **aucun autre code ne l'utilisait**.
- **L'argument de conception** : ne pas garder une classe qui ne porte aucun comportement propre. C'est le même principe que pour la fusion des deux batteries (3.8).
- **Conséquence sur le sujet** : la hiérarchie garde 14 classes pour 10 demandées. Une « copropriété avec bornes de recharge » se représente par un membre qui possède des véhicules.
- **Ce qu'on perd** : une borne partagée entre plusieurs véhicules, ou plus faible que le véhicule, ne peut plus être représentée séparément. Pour la seconde, il suffit de donner au véhicule la puissance de la borne.

### 3.16 La structure de la simulation
- **Une seule méthode publique, `simuler()`**, qui appelle `simulerHeure()` autant de fois que le pas contient d'heures. Un pas d'un jour fait donc 24 tours, et la météo change à chaque tour.
- **L'ordre d'une heure** : météo ; pour chaque membre, production, décalage des appareils, consommation, voitures, batteries ; batteries communautaires ; marché ; historiques ; et l'horloge **en dernier**, pour que toute l'heure porte la même date.
- **Un seul appel par équipement et par heure**, car chaque appel fait évoluer son état.
- **Les historiques** : une `List<BilanHoraire>` et une `List<ResultatMarcheHoraire>`. Rail-âne a préféré garder le résultat entier plutôt que deux listes de transactions et d'alertes : les résidus et les contrats non valides de chaque heure restent disponibles pour les indicateurs.

### 3.17 Le bilan d'un membre et son contrôle
- **Les colonnes** : `production` ne compte que les sources, `consommation` que les appareils. Les batteries et les voitures vont dans `charge` et `decharge`.
  - L'exemple qui a tranché : un panneau produit 10 kWh, la voiture en charge 5 à midi et les rend le soir. Les compter en production donnerait 15 kWh, ce qui est faux.
- **Le contrôle** : sur l'ensemble des membres, Σ `bilanRestant` = Σ (production − consommation − charge + décharge) − charge communautaire + décharge communautaire.
- **Pourquoi dans `BilanHoraire` et pas dans `BilanMembre` ?** Rail-âne l'a trouvé sur un exemple : un membre a 10 kWh de trop, la batterie communautaire en prend 4, il lui en reste 6. La formule individuelle donne 10, donc `BilanMembre` refuserait un bilan juste. Seul `BilanHoraire` connaît les flux communautaires.
- **À quoi il sert** : à chaque heure simulée, le programme vérifie qu'aucune énergie n'apparaît ni ne disparaît. Rail-âne avait remarqué un bilan impossible dans un test existant ; le contrôle le refuse désormais.

### 3.18 Le pilotage des batteries et du V2G
- **La décision** dépend de l'écart du membre, `production − consommation` : un excédent charge, un déficit décharge. L'écart est mis à jour après chaque appareil, avec la quantité **réellement** acceptée.
- **Une voiture sous sa réserve** se charge en priorité, même si le membre est en déficit. La recharge commence dès le branchement, ce qui règle aussi le cas d'un départ proche.
- **Le problème de la quantité** : `produireEnergie` injecte tout ce qui dépasse la réserve. Pour un déficit de 2 kWh, la voiture en injectait 7, et le surplus partait en vente.
- **La solution** : `injecter(instant, quantite)` et `charger(instant, quantite)`, écrites **dans le véhicule**, car lui seul connaît son branchement, son départ et sa réserve. Appeler `destocker` directement aurait contourné ces règles.
- **Un seul appel par voiture et par heure** : la limite de puissance s'applique à chaque appel, donc deux appels permettraient 14 kWh avec une borne de 7 kW.
- **Les voitures passent avant les batteries**, pour garantir d'abord le trajet. L'inconvénient : la voiture s'use un peu plus.

### 3.19 La batterie communautaire
- **Elle ne traite que le solde global**, pour laisser les membres échanger entre eux d'abord. Avec A +10, B −6 et C +2, le solde est de +6 : elle prend 5 à A et 1 à C, et il reste +5, −6 et +1 pour le marché.
- **La répartition se fait au prorata** des excédents pour une charge, des déficits pour une décharge.
- La correction d'arrondi sur le dernier membre, prévue au départ, a été abandonnée : la tolérance de 1e-9 kWh suffit.
- **Une limite assumée** : l'énergie est prise et rendue gratuitement. À confirmer en équipe.

### 3.20 La météo
- **`ProfilMeteo`** est une interface à une méthode, sur le modèle de `PolitiquePrixLimite`. Changer de saison ou lire un fichier ne demandera pas de modifier le gestionnaire (principe ouvert/fermé).
- **`MeteoJournaliere`** : soleil en `max(0, E_max × sin(π (h − 6) / 12))`, nul de 18 h à 6 h ; température en `T_moy + A × cos(2π (h − 15) / 24)`, maximale à 15 h ; vent constant.
- **Les limites** : le lever et le coucher sont fixes, il n'y a pas de nuages, le vent ne varie pas.
- Sans profil, la météo reste fixe, ce qui rend les tests simples et prévisibles.

### 3.21 Le décalage des appareils programmables
- **Le prix** vient du contrat du membre, connu à l'avance pour chaque heure, contrairement au prix du marché.
- **Le créneau** est l'heure la moins chère jusqu'à l'heure limite, la plus tôt en cas d'égalité. Il doit être **strictement** moins cher, donc il n'y a pas de seuil arbitraire à choisir.
- **Le soleil d'abord** : si la production du membre suffit, l'appareil démarre. Sinon, il quitterait un midi ensoleillé pour une nuit à bas prix, à l'inverse de l'objectif d'autoconsommation.
- **Les approximations** : seul le prix de l'heure de démarrage est comparé, et la consommation des autres appareils n'est pas déduite de la production.
- Avec un contrat à prix fixe, rien n'est jamais décalé.

### 3.22 Le scénario de démonstration (`ScenarioDemonstration`)
- **Trois membres** : une maison solaire avec batterie, une famille avec voiture V2G et lave-linge, un atelier avec éolienne. S'y ajoutent une batterie de quartier et une météo de juin.
- **Ce qu'on y voit en 24 h** (affichage par `AfficheScenario`, dans les tests) :
  - la nuit, la voiture alimente la famille ;
  - de 8 h à 18 h, la maison vend aux deux autres ; la batterie du quartier se remplit de 10 h à 14 h ;
  - de 18 h à 20 h, les trois membres n'ont plus besoin du marché, grâce aux batteries et à la voiture ;
  - le lave-linge prévu à 19 h tourne à 21 h, après la pointe de prix ;
  - la maison finit avec 4,11 € de plus, la famille 1,12 € et l'atelier 2,98 € de moins.
- **Une limite** : l'énergie dépensée pendant le trajet de la voiture n'est pas modélisée.
- Le scénario sert à la fois de **test d'intégration** et de **démonstration pour l'oral**.

---

## 4. Principes de conception (SOLID, DRY, patrons)

| Principe ou patron | Où dans le code | Argument |
|---|---|---|
| **Méthode template** | `SourceProduction.produireEnergie`, `SourceConsommation.consommerEnergie` (`final`) | Étapes communes écrites une fois ; les sous-classes ne fournissent que la partie variable (`puissanceKw`, `puissanceKwConso`) |
| **S (responsabilité unique)** | Le V2G expose ses capacités, le gestionnaire décide. L'appareil vérifie ses contraintes, le gestionnaire propose les créneaux | Chaque classe a une seule raison de changer |
| **O (ouvert/fermé)** | Le test « actif » est dans les sous-classes pilotables, pas dans les classes mères | Ajouter une source ne modifie pas `SourceProduction`. De même, `ProfilMeteo` permet une autre météo sans toucher au gestionnaire |
| **L (substitution de Liskov)** | Toute `SourceProduction` ou `SourceConsommation` respecte le contrat : résultat dans `[0, Pmax] × 1 h` | Garanti par le `final` et le plafonnement |
| **I (ségrégation des interfaces)** | `Pilotable` n'est implémentée que par la cogénération, les appareils programmables et le V2G. Le V2G implémente `Producteur`, `Consommateur` et `Pilotable` | On n'implémente que ce dont on a besoin |
| **D (inversion des dépendances) et absence de cycle** | `equipements` ne dépend pas de `simulation` ; le gestionnaire appelle les équipements par leurs interfaces | Pas de dépendance circulaire entre paquets |
| **DRY** | Une seule classe `Batterie` ; `verifierDepart` privée dans le V2G ; méthodes privées de la PAC ; `demarrageProgramme` dans la classe mère | La dette restante est `DUREE_REFERENCE_H`, présente en 3 exemplaires |
| **Séparation commande et requête** | `besoinEnergie()` sans effet de bord | Une question ne modifie pas l'état |
| **Encapsulation** | Attributs `private`, accès par getters ; constantes `private static final` ; validations dans les constructeurs | Un objet invalide ne peut pas exister |
| **Patron Stratégie** (déjà existant) | Tarification du marché (fixe, enchère, dynamique) ; `ProfilMeteo` et `PolitiquePrixLimite` suivent la même idée | Exigé par le sujet pour la tarification |

---

## 5. Cas limites et robustesse

| Cas | Traitement | Justification |
|---|---|---|
| Puissance brute négative (arrondi d'un sinus) | Ramenée à 0 | Ce n'est pas un bug : on évite d'interrompre la simulation |
| Puissance au-dessus de la puissance nominale ou maximale | Plafonnée | Limite physique de l'installation |
| Vent exactement égal à `ventMax` | 0 | Vitesse de coupure, seuil de sécurité |
| Vent exactement égal à `ventMin` ou `ventNominal` | Continuité : f = 0, puis f = 1 | Pas de saut |
| Marée à minuit | Temps continu depuis une référence | Une marée ne se remet pas à zéro |
| Courant inverse | `|sin|³` | La turbine produit dans les deux sens |
| `stocker` ou `destocker` avec une quantité négative | `IllegalArgumentException` | Signaler l'erreur plutôt que la masquer |
| Usure qui fait passer la capacité sous l'état de charge | État de charge ramené à la capacité effective | Pas d'exception, énergie perdue avec l'usure |
| Capacité effective nulle | Garde-fou dans le `while` | Pas de boucle infinie |
| Arrondis à la charge et à la décharge | Bornes sur le **résultat** | État de charge toujours dans [0, capEff] |
| Capacité effective sous `reserveMin` | Documenté | Réserve inatteignable |
| Programmation passée, puis désactivation | Déclenchement unique (`null`) | Plus de réactivation fantôme |
| `estActif()` avant tout appel de production ou de consommation | Documenté comme effet de bord | Le démarrage et le départ sont détectés à l'appel |
| `decalerSelonPrix` sans heure limite, avec un créneau `null`, au prix égal au seuil, ou après l'heure limite | `false`, rien n'est modifié | Prudence |
| Heure limite avant le début souhaité | `IllegalArgumentException` | Incohérent |
| Cycle de durée non entière | Dernière heure au prorata | Approximation horaire |
| Chauffe-eau incapable de tout réchauffer en 1 h | Température atteinte conservée | État physique |
| COP par grand froid | Plancher à 1 | Le modèle linéaire deviendrait négatif |
| T_ext ≥ consigne | P_th = 0 | Pas de chauffage nécessaire |
| Voiture débranchée, partie ou sous sa réserve | N'injecte rien | Règles vérifiées dans le véhicule |
| Voiture sous sa réserve et membre en déficit | Se charge quand même | Le trajet est prioritaire |
| Batterie communautaire quand la communauté est à l'équilibre | Ne bouge pas | Les membres échangent directement |
| Bilans restants incohérents avec les flux | `IllegalArgumentException` | De l'énergie serait créée ou perdue |
| Contrat non valide pendant la recherche d'un créneau | L'appareil démarre comme prévu | La simulation continue |
| Aucun créneau strictement moins cher | Pas de décalage | Reporter sans gain n'a pas d'intérêt |
| Paramètres non physiques (k, volumes, COP < 1, kLogement < 0, puissances ≤ 0, rendement hors ]0, 1]) | `IllegalArgumentException` dans les constructeurs | Validation à la construction |

---

## 6. Erreurs, bugs et rebondissements
*Matière première pour la métacognition : ce que la démarche a permis de détecter, et ce que Rail-âne en retient.*

### 6.1 Les erreurs de raisonnement de Rail-âne (corrigées par les questions)
| Erreur | Correction | Leçon |
|---|---|---|
| Passer `puissanceNominale` en paramètre (crue inaccessible car `private`) | Le getter `public` suffit | Distinguer l'accès au champ de l'accès par l'interface publique |
| L'heure viendrait « du modèle de marée » | L'instant est transmis par `produireEnergie` | Le modèle **consomme** l'heure, il ne la fournit pas |
| Multiplier par la durée du pas dans `produireEnergie` | Le gestionnaire le fait déjà (1a) | Attention à la double prise en compte |
| Cogénération désactivée produisant la chaleur seule ou l'électricité seule | Moteur arrêté, aucune production | Revenir au phénomène physique |
| Montée de l'éolienne `(v/vN)³` | `((v − vmin)/(vN − vmin))³` | Vérifier la continuité aux bornes |
| Hydrolienne avec `getHour()` et `max(0, sin)` | Temps continu et `|sin|` | Le temps ne repart pas à zéro ; le reflux produit aussi |
| « Prendre l'opposé » d'une quantité négative | Lever une exception | Ne pas masquer les bugs |
| Capacité de production = puissance moyenne | Puissance **maximale** | Lire précisément le contrat de l'interface |
| Cycles comptés avec l'énergie côté réseau | Énergie sortie de la batterie | Choisir la bonne quantité selon le phénomène (usure) |
| « Le besoin est constant » | Il dépend de l'état | Comparer deux situations concrètes |
| Borne de plafonnement = maximum du besoin | `puissanceConsommee` | Même logique que `puissanceNominale` |
| L'appareil appelle le gestionnaire | Dépendance circulaire, donc le sens inverse | Raisonner en dépendances entre paquets |
| Décalage indéfini | Limité par l'heure limite de démarrage | Contradiction relevée par Rail-âne sans aide |
| COP à −30 °C = 6,7 | −0,7 (signe perdu) | Faire l'application numérique avec les signes, puis vérifier la vraisemblance physique |
| Besoin du lave-linge = « 1 kW » | 2 kWh | **Toujours vérifier l'unité** (puissance ou énergie) |
| `bilanRestant` = production − consommation | Il manque les stockages, puis les flux communautaires | Tester une formule sur un exemple chiffré |
| « Rendre est une production » | Une batterie rend ce qu'elle a pris | Faire le total de la journée : 15 kWh au lieu de 10 |
| « Le déstockage n'a pas lieu » si la voiture est débranchée | `destocker` vient de `Stockage`, qui ignore le branchement | Vérifier quelle classe connaît la règle |

### 6.2 Les bugs de code détectés en relecture
- **Production** : champ `private` lu dans une sous-classe (compilation impossible) ; getter redéfini inutilement ; `actif` impossible à passer à `true` dans le panneau (production toujours nulle) ; commentaire copié-collé de l'hydrolienne dans l'éolienne ; réactivation de la cogénération après une désactivation ; constantes de l'hydrolienne passées en attributs d'instance (régression) ; conditions redondantes (branches impossibles à couvrir).
- **Stockage** : 4 getters supprimés (le V2G ne compilait plus) ; boucle infinie quand la capacité effective est nulle (le garde-fou était **après** la boucle) ; bornes appliquées à la variation au lieu du résultat ; code mort (`incrementerCycles`, `setEtatCharge`) ; un `;` isolé.
- **V2G** : méthode `besoinReserve()` oubliée ; réaffectations inutiles dans le constructeur.
- **Consommation** :
  - signature `besoinEnergie(LocalDateTime)` différente de l'interface, donc `@Override` en échec ;
  - `extends` manquant dans `ChauffeEau` ;
  - `kLogement` jamais affecté (`final`, donc une erreur ; sans `final`, il aurait valu 0 et la PAC n'aurait jamais rien consommé) ;
  - **validations inversées** dans la PAC (`if (kLogement >= 0) throw`), donc **aucune PAC réelle constructible** ;
  - `DUREE_REFERENCE_H` redéclarée, ce qui **masque** la constante héritée ;
  - besoin de la PAC avec effet de bord ;
  - besoin du lave-linge égal au cycle entier ;
  - heure limite figée à la construction ;
  - paramètre inutile laissé dans deux constructeurs ;
  - attribut redondant `cycleEnCours` ;
  - constante non `static` et nombre magique `1.163` répété 3 fois.
- **Simulation** :
  - bilan total comparé à 0 au lieu de la somme des bilans restants (toute communauté avec un surplus aurait été refusée) ;
  - `return` placé dans la boucle de `calculerProduction` : la compilation est refusée, mais l'éditeur l'avait masqué (section 6.4) ;
  - dans `injecter`, minimum pris entre une quantité côté réseau et une quantité côté batterie (1,6 kWh livrés au lieu de 2), et `Math.max(0, …)` oublié, donc une exception sous la réserve. **Un ancien test a détecté cette régression.**

### 6.3 Les erreurs dans les valeurs de test
- **Production** : 5 valeurs sur 5 justes ; 2 `@Disabled` oubliés.
- **Stockage** : 2 valeurs fausses, donc **build en échec**. L'une était **copiée du test précédent** (3,2 au lieu de 9), l'autre utilisait le mauvais taux de dégradation (9 au lieu de 5). Le test a joué son rôle : ce n'était pas le code qui était faux, mais l'attente.
- **Consommation** : 10 valeurs sur 10 justes.
- **Simulation** : les valeurs calculées par Rail-âne sont toutes justes. Deux valeurs du test de décharge (3 et 0,25 kWh) ont été calculées par l'IA, à la demande de Rail-âne.
- **Un test du binôme** contenait des bilans impossibles (5 produits, 1 consommé, 2 restants). Le contrôle de `BilanHoraire` les a refusés, et ils ont été corrigés.

### 6.4 Les incidents d'outillage
- `sed` a converti les fins de ligne CRLF en LF, et un diff de tout le dépôt est apparu ; les CRLF ont été restaurées.
- Somme de contrôle du JDK comparée par erreur à celle de l'installateur `.msi` ; c'était celle de l'archive `.zip`.
- Maven 3.9.9 affichait des avertissements de la JVM sous Java 27 ; passage à 3.9.16.
- Fausses erreurs de l'IDE : projet Maven non importé.
- Fichiers non enregistrés lors de plusieurs relectures, et onglets d'**autres branches** restés ouverts, avec un risque de mélanger les branches en enregistrant.
- Erreur d'encodage des accents dans un fichier, lors d'une substitution automatique dans la Javadoc ; repérée et corrigée.
- Ancien commit encore visible après le force-push : c'est le comportement normal de GitHub.
- **Maven trompé par l'éditeur** : l'extension Java écrit dans `target/classes` même quand le code est faux, et Maven croit alors tout compilé. Les tests sont lancés sur une copie neuve du projet.
- **Tests écrasés** : six tests ont disparu quand l'éditeur a enregistré une ancienne version du fichier. Repéré parce que le **nombre** de tests avait baissé, alors que tout était vert.
- **Formatage automatique** : l'éditeur recoupait la Javadoc à chaque enregistrement. Réglage : `"java.format.comments.enabled": false`.
- **Envoi par le site de GitHub** : il écrase les fichiers sans fusionner (voir 28/12). Passer par une branche et une PR.

---

## 7. Qualité : tests, Javadoc, conventions

### 7.1 Les tests (JUnit 5, JaCoCo)
| Partie | Fichiers | Tests | Couverture des branches |
|---|---|---|---|
| Production | `SourceProductionTest`, `PanneauSolaireTest`, `EolienneTest`, `HydrolienneTest`, `CogenerationTest` | 33 | 100 % |
| Stockage | `StockageTest`, `BatterieTest`, `VehiculeElectriqueV2GTest` | 34 | 100 % (Stockage 22/22, V2G 14/14) |
| Consommation | `SourceConsommationTest`, `ApplianceProgrammableTest`, `PompeAChaleurTest`, `LaveLingeTest`, `ChauffeEauTest` | 47 | 100 % |
| Équipements communs | Tests de base des équipements | 5 | — |
| Marché, contrats, membres, réseau (RaphPrt) | `MarcheEnergieTest`, `TransactionTest`, `ContratTest`, `MembreCommunauteTest`, `ZoneReseauTest`… | 107 | 93 à 100 % selon le paquet |
| Simulation | `GestionnaireCommunauteTest`, `DecalageAppareilsTest`, `ScenarioDemonstrationTest`, `EtapeMarcheTest`, tests d’indicateurs, suggestions, bilans et intégration | 91 | — |

**État au 30/12** : 317 tests, tous réussis (0 échec, 0 erreur, 0 ignoré), avec Java 27. Le rapport JaCoCo donne 97,35 % des lignes, 95,94 % des branches et 97,70 % des instructions. La simulation compte 91 tests, dont les tests unitaires des indicateurs, suggestions, bilans et résultats de marché, ainsi que deux tests d’intégration du parcours complet. Les tests ajoutés depuis au V2G (5) et à la météo (13) ne sont pas dans les lignes du Sprint 1.

- **Les techniques employées** :
  - **sous-classes de test** pour tester une classe abstraite (`SourceFixe`, `ConsoFixe`, `ApplianceFixe`) ;
  - tests des **bornes exactes** (ventMin, ventNominal, ventMax, heure limite égale au créneau, prix égal au seuil) ;
  - tests d'**exceptions** (`assertThrows`) ;
  - test anti-boucle infinie avec un délai maximal (`assertTimeout`) ;
  - scénarios en plusieurs étapes (programmation, démarrage, désactivation, déclenchement unique ; pause et reprise) ;
  - test d'**absence d'effet de bord** (le besoin ne démarre pas la PAC) ;
  - **test d'intégration** : trois membres pendant 24 h, avec des propriétés générales (l'argent se déplace sans être créé, la voiture garde sa réserve, le réseau n'est jamais saturé).
- **La méthode** : l'IA écrit le squelette, **Rail-âne calcule les valeurs attendues** à la main avec ses formules. Ça prouve la maîtrise des modèles, et ça a révélé des erreurs d'attente sans masquer de bug de code.
- **Le marqueur `Double.NaN` dans les TODO** : `assertEquals(NaN, x)` échoue toujours, donc un oubli ne peut pas passer par hasard, contrairement à un 0 en attente.
- La couverture à 100 % des branches a imposé de supprimer des **conditions redondantes** : la couverture a servi d'outil de **simplification** du code.

### 7.2 La Javadoc
- Rédigée par l'IA à partir du code fonctionnel de Rail-âne (usage autorisé par le sujet), **relue par Rail-âne**, en particulier les phrases qui décrivent ses choix.
- Vérifiée avec `javadoc -Xdoclint:all` : 0 avertissement sur les 13 classes du Sprint 1. Le 29/12, étendue par l'IA à **tout le projet**, y compris les champs privés : il reste un seul avertissement, sur le constructeur par défaut d'`EnchereMeilleurPrix`. **Chaque auteur doit relire la Javadoc ajoutée à ses classes.**
- **Contenu** : le modèle et les formules dans la Javadoc de chaque classe, les unités de tous les champs, `@param`, `@return` et `@throws`, **les effets de bord, les approximations, les limites et les cas limites**. Une Javadoc **décrit** le comportement, elle ne le **critique** pas (erreur corrigée sur la cogénération).

### 7.3 Les conventions adoptées
- Constantes en `private static final` et en MAJUSCULES, en tête de classe ; méthodes en lowerCamelCase.
- Validations **avant** les affectations dans les constructeurs.
- `@Override` systématique.
- Pas de nombres magiques : constantes nommées avec leur unité en commentaire.
- **À convenir dans l'équipe** : un réglage de formatage commun. L'éditeur de Rail-âne reformatait les fichiers et gonflait les diffs.

---

## 8. Matériau pour le rapport, section par section

### Ce qui est nouveau depuis le 27/12
| Section du rapport | À ajouter ou à corriger | Source |
|---|---|---|
| Architecture | **Retirer `BornedeRecharge`** du diagramme et de sa légende (`04_architecture.tex`, vers les lignes 66 et 106). Récrire le paragraphe sur la borne (ligne 112) : deux placements, puis suppression | 3.15 |
| Architecture | Compléter « Simulation et interfaces utilisateur » : ordre d'une heure, contrat entre les deux moitiés du binôme, `ProfilMeteo` | 3.16, 3.20 |
| Méthode de travail | Le passage sur la borne (`07_methode_travail.tex`, ligne 99) est à revoir ; ajouter le partage à deux et l'incident du 28/12 | 2, 6.4 |
| Modèles physiques | Météo journalière | 3.20 |
| Fonctionnalités ajoutées | Batterie communautaire, V2G piloté, décalage selon le prix ; retirer la borne si elle y est citée | 3.18 à 3.21 |
| Qualité | 317 tests réussis, 97,35 % des lignes et 95,94 % des branches, contrôle de cohérence à chaque heure, intégration marché/gestionnaire/indicateurs | 3.17, 7.1 |
| Cahier des charges | Limites : batterie communautaire gratuite, trajet de la voiture non modélisé, approximations du décalage | 3.19 à 3.22 |


### Cahier des charges
- Reformuler les exigences du sujet, puis les **hypothèses de modélisation** : pas horaire, quantités côté réseau, marée semi-diurne, régime établi pour la PAC, température homogène du ballon.
- Lister les **limites assumées** : pas d'inertie thermique, puissance du lave-linge constante, usure linéaire, COP linéaire par morceaux, pas de stratification du ballon.
- **Justifier les écarts de nommage avec le sujet** : `BatterieDomestique` est devenue `Batterie` (section 3.8).
- Signaler honnêtement ce qui ne sera pas couvert, si c'est le cas au rendu (voir 1.8).

### Nouvelles fonctionnalités ajoutées au cahier des charges de base (section imposée)
- Reprendre la liste « au-delà du sujet » de la section 1.8. Pour chaque ajout, dire **ce qu'il apporte** au démonstrateur : réalisme physique, pilotage par le prix, priorité de recharge du V2G, etc.

### Architecture et diagrammes
- **Diagramme de classes** :
  - hiérarchie `Equipement`, puis `SourceProduction`, `Stockage` et `SourceConsommation`, puis leurs sous-classes ;
  - `Batterie` unique ;
  - interfaces `Producteur`, `Consommateur`, `Stockable` et `Pilotable` ;
  - **montrer les méthodes template** (`final`) et les méthodes abstraites `protected`.
- **Diagramme de composants** : les paquets et le **sens des dépendances** (`simulation` → `equipements`, jamais l'inverse).
- **Justifications** : sections 3 et 4 de ce journal. Mettre en avant les **revirements** (batterie unique, borne déplacée puis supprimée, heure limite par cycle), qui montrent une conception réfléchie et non plaquée.
- **Un diagramme de séquence possible** : le gestionnaire appelle `produireEnergie`, qui appelle `puissanceKw` puis plafonne ; ou le gestionnaire appelle `decalerSelonPrix`, qui appelle `reprogrammer`.

### Modèles physiques (une sous-section valorisante)
- Éolienne et hydrolienne : P = ½ ρ S v³ (et la limite de Betz). Chauffe-eau : Newton, bilan de mélange, capacité thermique massique. PAC : Fourier, coefficient de déperdition, COP et Carnot, plancher à 1. Batterie : rendement aller-retour r², cycles équivalents.
- Pour chacun : la formule, sa justification, ses limites et les valeurs de test.

### Tests et qualité
- La section 7.1 (tableau, techniques, 100 % des branches sur le noyau métier).
- La méthode « l'IA écrit le squelette, Rail-âne calcule les attentes », et le cas des 2 attentes fausses détectées par le build.
- La Javadoc sans aucun avertissement en mode strict.

### Organisation et méthode de travail
- **Sprints** : 0 fondations, 1 noyau métier, 2 simulation et console, 3 interface graphique et qualité, 4 livrables.
- **Git** : une branche par partie, **branches empilées** pour ne pas attendre les relectures, PR relues, `git mv` pour garder l'historique, réécriture propre du commit du Sprint 0.
- **Estimation de charge** et suivi du chemin critique (le gestionnaire est le plus gros risque).

### Journal des prompts
- La section 9 de ce journal, à recopier dans `liste_prompts.ods` et le Google Sheet.

### Métacognition sur l'IA (1 à 2 pages)
- **Le choix d'un cadre socratique** : l'IA ne donne pas la réponse ; elle pose le problème et fait raisonner Rail-âne ; au plus 3 tours, puis elle donne la réponse justifiée.
- **Ce que ça a apporté à Rail-âne** : savoir justifier **chaque** choix (préparation directe à la soutenance, où chacun peut être interrogé sur tout) ; plusieurs corrections faites sans aide (le décalage indéfini, le cas limite de ventMax trouvé par intuition, la vérification « actif » non commune).
- **Ce que l'IA a détecté** et que Rail-âne n'aurait pas vu sans aide : la boucle infinie, les bornes mal placées, l'effet de bord de `besoinEnergie`, les validations inversées, la dépendance circulaire.
- **Les limites et les vigilances** :
  - les formules de la PAC et du chauffe-eau, obtenues avec une IA, il a fallu les **comprendre** et les **retrouver** (Fourier, bilan d'énergie) avant de les adopter ;
  - le modèle linéaire du COP « tiré » d'une IA était **faux par grand froid**, ce qu'une simple application numérique a révélé ;
  - l'IA s'est aussi trompée : son guide sous-estimait les modifications de `BornedeRecharge` (il ne suffisait pas de changer le `extends`) ;
  - lors d'une substitution automatique, elle a cassé l'encodage d'un fichier. **Tout ce qu'elle produit doit être vérifié.**
- **À partir du Sprint 2**, à dire honnêtement :
  - pour tenir les délais, l'IA a **proposé** les règles de la batterie communautaire, de la météo et du décalage, au lieu de les faire trouver ; Rail-âne les a codées et doit savoir les défendre ;
  - le scénario de démonstration et la Javadoc de tout le projet ont été écrits par l'IA ;
  - la suppression de la borne vient d'un conseil de l'IA, accepté par Rail-âne.
- **La répartition des rôles** : Rail-âne pour les décisions et le code ; l'IA pour les questions, la relecture, la Javadoc relue et les squelettes de tests ; Rail-âne pour les valeurs attendues.
- **Le temps** : la méthode socratique est plus lente qu'une réponse directe (environ 4 à 7 h par partie), mais c'est un investissement pour la soutenance.

---

## 9. Journal des prompts : entrées à reporter
*Format : date · membre · outil · demande · résultat · modifications et justification.*

1. **26/12** · Rail-âne · Claude Code · « Résumer le sujet et l'état du dépôt, proposer un plan de sprints selon l'usage responsable de l'IA » · Résumé, plan en 5 sprints, règles d'IA responsable · Plan adopté, répartition A/B/C/D à valider en équipe.
2. **26/12** · Rail-âne · Claude Code · « Lancer le Sprint 0 : Maven, paquets en minuscules », puis « passer à Java 27 » · `pom.xml`, wrapper, restructuration, README, Java 27 (versions de JaCoCo, JavaFX et Maven vérifiées) · Commit réécrit en un seul (`36e76d8`), pas de co-auteur.
3. **26/12** · Rail-âne · Claude Code · Questions socratiques sur la modélisation de la production, relecture du code, rédaction de la Javadoc, squelettes de tests · Décisions prises par Rail-âne : unité de temps, méthode template, montée cubique, arrêt à ventMax, marée en `|sin|³`, cogénération pilotable avec déclenchement unique ; code écrit par Rail-âne ; Javadoc et squelettes générés puis relus ; valeurs attendues calculées par Rail-âne (`dd583b1`).
4. **26/12** · Rail-âne · Claude Code · Estimation de la charge restante · 75 à 110 h, tableau par sprint · Sert à la répartition dans l'équipe.
5. **26/12** · Rail-âne · Claude Code · Questions socratiques sur le stockage et le V2G, relectures, Javadoc, squelettes de tests · Décisions prises par Rail-âne : cycles équivalents, rendement unique côté réseau, puissance maximale unique, exception sur une quantité négative, une seule classe `Batterie`, réserve et heure de départ du V2G ; code écrit par Rail-âne ; Javadoc générée puis relue ; 2 valeurs de test corrigées après l'échec du build (`ce8948b`).
6. **27/12** · Rail-âne · Claude Code · Questions socratiques sur la consommation, relectures, Javadoc, squelettes de tests · Décisions prises par Rail-âne : méthode template, besoin selon l'état, heure limite fixée à chaque cycle, modèles PAC (COP avec plancher à 1) et chauffe-eau (Newton et soutirage), borne hors de `SourceConsommation` ; **formules de départ du chauffe-eau et de la PAC trouvées avec l'aide d'une IA, puis discutées, corrigées (COP par grand froid) et justifiées physiquement** ; code écrit par Rail-âne ; Javadoc générée puis relue ; 10 valeurs de test calculées par Rail-âne.
7. **27/12** · Rail-âne · Claude Code · Rédaction de ce journal de bord personnel à partir de l'historique de la discussion · Document de synthèse pour le rapport et le transfert de contexte · Relu par Rail-âne.
8. **29/12** · Rail-âne · Claude Code · Structure de `GestionnaireCommunaute`, questions sur le bilan restant et les historiques, relectures, tests · Décisions prises par Rail-âne : garder le résultat complet du marché, placer le contrôle de cohérence dans `BilanHoraire` ; code écrit par Rail-âne ; bugs de comparaison et de `return` corrigés après relecture (`959be45`).
9. **29/12** · Rail-âne · Claude Code · Pilotage des batteries et du V2G · Rail-âne a conclu que la production de la journée ne change pas quand la voiture rend son énergie, et que la quantité injectée doit être limitée dans la classe du véhicule ; règle de décision complétée par l'IA ; deux valeurs de test calculées par l'IA (3 et 0,25 kWh) ; code écrit par Rail-âne, `injecter` corrigé après deux erreurs (`10bf6a3`).
10. **29/12** · Rail-âne · Claude Code · « Accélérer » : guides pour la batterie communautaire et la météo · Règles et formules proposées par l'IA avec leur justification ; code écrit par Rail-âne sans erreur de logique (`10bf6a3`).
11. **29/12** · Rail-âne · Claude Code · Guide pour le décalage des appareils programmables · Règle proposée par l'IA (prix du contrat, créneau le moins cher, soleil d'abord) ; code écrit par Rail-âne, juste du premier coup.
12. **29/12** · Rail-âne · Claude Code · « Mettre à jour la Javadoc de tout le projet, préparer le scénario, supprimer la borne, mettre à jour le journal » · Javadoc, scénario et tests d'intégration écrits par l'IA ; un contrôle automatique a vérifié que la Javadoc ne modifiait aucune ligne de code · **À relire par Rail-âne et par l'auteur de chaque classe.**
13. **30/12** · Mat-rgb66 · Codex · Terminer les points 6 à 8 du Sprint 2 : `suggererMembre`, tests JUnit et intégration finale selon la checklist · Indicateurs et suggestion vérifiés ; règle de capacité partielle appliquée et test `EtapeMarcheTest` corrigé ; tests unitaires et deux tests d’intégration ajoutés · Avec Java 27, les 317 tests passent ; JaCoCo rapporte 97,35 % des lignes et 95,94 % des branches. Travail destiné à la branche `mateo-simulation-sprint2`.
14. **30/12** · Rail-âne · Claude Code · Répartition de la console à deux, puis socle commun · Découpage, signatures, Javadoc, `ActionMenu`, `ActionChargerScenario`, `Main` et 23 tests écrits par l'IA ; les 11 méthodes de `Saisie`, `Session` et `MenuPrincipal` codées par Rail-âne à partir d'indications, puis relues par l'IA (aucune erreur de logique ; messages et Javadoc retouchés).
15. **02/01** · Mat-rgb66 · Codex · Ajouter des tests unitaires pour l’interface et dépasser 90 % de couverture · Inspection de `AgoraApp` et `Graphiques`, puis ajout de `GraphiquesTest` : rendu des graphiques vides et après une journée simulée, libellés français/anglais, démarrage de la fenêtre JavaFX et vérification de son état initial · `mvnw.cmd verify` réussit : 375 tests, aucune erreur ; JaCoCo rapporte 91,8 % de couverture des lignes.
16. **02/01** · Rail-âne · Claude Code · « Corriger ces points dans le code » (courbe d'autoconsommation, traduction, Javadoc décalée, test de panne, `.gitignore`) · Corrections, table de traduction et tests (`PanneEquipementTest`, `AgoraAppTest`, `TraductionTest`) écrits par l'IA · 412 tests réussis ; JaCoCo : 95,0 % des lignes, 91,7 % des branches · **À relire par Rail-âne, erte et RaphPrt.**

---

## 10. Questions probables en soutenance
- **Pourquoi `produireEnergie` renvoie-t-elle l'énergie sur une heure ?** La signature est imposée, la durée du pas n'est pas connue de l'équipement, et un pas d'un jour doit de toute façon être découpé en heures pour suivre la météo.
- **Pourquoi une méthode template, et pourquoi `final` ?** Pour le DRY, et pour qu'aucune sous-classe ne contourne le plafonnement.
- **Pourquoi plafonner avant de multiplier par la durée ?** La capacité est une puissance. Comparer des kWh à des kW serait faux dès que la durée change.
- **Pourquoi renvoyer 0 plutôt qu'une exception pour une puissance négative ?** Les arrondis en `double` en produisent ; ce n'est pas une erreur de programmation.
- **Pourquoi lever une exception pour une quantité négative passée à `stocker` ?** Ici, c'est une erreur de l'appelant. La corriger silencieusement masquerait le bug.
- **Pourquoi la puissance varie-t-elle comme v³ ?** C'est la puissance cinétique d'un fluide qui traverse une surface : P = ½ ρ S v³.
- **Pourquoi `|sin|³` pour l'hydrolienne ?** Le courant de marée s'inverse et la turbine produit dans les deux sens ; la puissance varie comme le cube de la vitesse.
- **Pourquoi une seule classe `Batterie` ?** Les deux classes avaient un comportement identique ; l'appartenance est portée par le détenteur (un membre ou le gestionnaire).
- **Côté réseau ou côté batterie ?** Côté réseau, puisque c'est ce que le gestionnaire facture et équilibre. L'usure, elle, est comptée côté batterie.
- **Qui décide de charger ou d'injecter ?** Le gestionnaire (SRP) ; le véhicule expose `besoinEnergie()`, `besoinReserve()`, `produireEnergie()` et `consommerEnergie()`.
- **Pourquoi l'appareil n'appelle-t-il pas le gestionnaire ?** Ce serait une dépendance circulaire entre paquets.
- **Que se passe-t-il si `reprogrammer()` dépasse l'heure limite ?** C'est possible : seule `decalerSelonPrix` la vérifie, et c'est documenté.
- **Pourquoi un COP plancher à 1 ?** Le modèle linéaire devient négatif par grand froid ; en dessous, la PAC fonctionne comme une résistance électrique.
- **D'où vient P_th = K × ΔT ?** De la loi de Fourier sur les parois et le renouvellement d'air, en régime établi.
- **D'où vient le 1,163 ?** De c = 4186 J/(kg·K) et de 1 L ≈ 1 kg, divisés par 3600 s/h.
- **Pourquoi k ≤ 1 pour le chauffe-eau ?** Avec ce schéma explicite, k > 1 ferait passer l'eau sous la température ambiante.
- **Pourquoi `estActif()` peut-il être faux après l'instant programmé ?** Le démarrage est détecté à l'appel de la consommation ou de la production ; c'est un effet de bord documenté.
- **Pourquoi n'y a-t-il pas de borne de recharge ?** Le véhicule porte déjà la puissance maximale et le branchement ; la borne n'avait aucun comportement propre (section 3.15).
- **Comment savez-vous que la simulation ne crée pas d'énergie ?** `BilanHoraire` compare à chaque heure les bilans restants aux flux et lève une exception au moindre écart.
- **Pourquoi la batterie communautaire ne prend-elle pas tout l'excédent ?** Elle ne traite que le solde global, pour laisser les échanges entre membres se faire d'abord.
- **Pourquoi une décharge n'est-elle pas une production ?** L'énergie a déjà été comptée quand elle a été produite ; la recompter fausserait l'autoconsommation.
- **Pourquoi les voitures avant les batteries ?** Pour garantir d'abord le trajet du conducteur.
- **Comment l'appareil connaît-il l'heure la moins chère ?** Il ne la connaît pas : le gestionnaire la cherche dans le contrat du membre et la propose ; l'appareil vérifie son heure limite.
- **Comment avez-vous testé une classe abstraite ?** Avec une sous-classe de test minimale qui renvoie une valeur choisie.
- **Comment l'IA a-t-elle été utilisée ?** Avec un cadre socratique, du code écrit par Rail-âne, une Javadoc et des squelettes générés puis relus, et des valeurs de test calculées par Rail-âne. Section 8, métacognition.
