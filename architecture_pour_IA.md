# Architecture Java - Communauté énergétique (P2P)
Légende: `A:` abstraite | `I:` interface | `E:` enum | `C:` classe | `<` hérite | `~` implémente | `->` utilise/contient

## interfaces
- I:Producteur: produireEnergie(instant), capaciteProduction()
- I:Consommateur: consommerEnergie(instant), besoinEnergie()
- I:Stockable: stocker(qte), destocker(qte), niveauStock()
- I:Negociable: proposerOffre(offre), accepterOffre(offre), retirerOffre(offre)
- I:Pilotable: activer(), desactiver(), reprogrammer(instant)

## membres
- A:MembreCommunaute ~Negociable: id(UUID), Position, Contrat, solde, seuilDecouvert, histConso, histProd, List<Equipement>; mettreAJourSolde() [refus si < seuil -> SoldeInsuffisantException], ajouterHistorique(), getEquipementsParType()
- C:ProsommateurResidentiel < MembreCommunaute: nbOccupants, seuil faible
- C:ProsommateurProfessionnel < MembreCommunaute: volumeContractuelMin, contraintes contractuelles, seuil élevé

## equipements
- A:Equipement: id, nom, ZoneReseau (produire()/consommer() interrogent ZoneReseau pour facteurs env.)
- A:SourceProduction < Equipement ~Producteur: puissanceNominale
- A:Stockage < Equipement ~Stockable: capacite, etatCharge, nbCycles, tauxDegradation
- A:SourceConsommation < Equipement ~Consommateur: puissanceConsommee
- C:PanneauSolaire < SourceProduction: surface, rendement (dépend ensoleillement)
- C:Eolienne < SourceProduction: ventMin/Nominal/Max (dépend vent)
- C:Hydrolienne < SourceProduction
- C:Cogeneration < SourceProduction
- C:BatterieDomestique < Stockage
- C:BatterieCommunautaire < Stockage
- C:VehiculeElectriqueV2G < Stockage ~Producteur,Consommateur,Pilotable
- C:BornedeRecharge < SourceConsommation ~Pilotable
- A/C:ApplianceProgrammable < SourceConsommation ~Pilotable (décale selon prix)
- C:ChauffeEau < ApplianceProgrammable
- C:LaveLinge < ApplianceProgrammable
- C:PompeAChaleur < ApplianceProgrammable

## reseau
- C:ZoneReseau: capaciteMaxTransit, coefPertes, ConditionsEnvironnementales, List<AlerteReseau>; calculerPertes(distance), verifierCapacite(flux) [surcharge -> refus/renégo + AlerteReseau], getFacteursEnvironnementaux()
- C:ConditionsEnvironnementales: ensoleillement, vitesseVent, temperature
- C:Position: x, y; calculerDistance(autre)
- C:AlerteReseau: horodatage, type(surcharge), fluxConcerne

## marche
- C:MarcheEnergie: carnet d'ordres (offres vente + demandes achat), StrategieTarification courante, List<Transaction>; soumettreOffre(), matcher(), changerStrategie()
- C:Offre: membreEmetteur, type(VENTE|ACHAT), quantite, prixLimite
- C:Transaction: horodatage, quantite, prix, vendeur, acheteur, StatutTransaction
- E:StatutTransaction: PROPOSEE, ACCEPTEE, EXECUTEE, ANNULEE, REJETEE_RESEAU
- I:StrategieTarification (patron Stratégie): calculerPrix(offres, demandes, instant)
  - C:PrixFixeCommunautaire ~StrategieTarification
  - C:EnchereMeilleurPrix ~StrategieTarification
  - C:TarificationDynamique ~StrategieTarification (heure + équilibre offre/demande)

## contrats
- A:Contrat: id, dateDebut, dateFin; calculerFacture() [abstraite], estExpire() -> ContratExpireException
- C:ContratFixe < Contrat: prixUnitaireFixe
- C:ContratVariable < Contrat: prix indexé heure/marché
- C:ContratCommunautaire < Contrat: tarif préférentiel intra-communauté
- Choix: héritage (calculerFacture redéfinie par sous-classe)

## exceptions
- A:EnergieException < Exception
- C:OffreInvalideException < EnergieException
- C:SoldeInsuffisantException < EnergieException
- C:DepassementCapaciteReseauException < EnergieException
- C:ContratExpireException < EnergieException

## simulation
- E:PasDeTemps: HEURE, JOUR
- C:GestionnaireCommunaute: List<MembreCommunaute>, ZoneReseau, MarcheEnergie, PasDeTemps, histTransactions, histAlertes; simuler(), calculerTauxAutoconsommation(), calculerEconomies(membre), suggererMembre(EXCEDENT|DEFICIT) [critères: disponibilité + distance]
- C:IndicateursPerformance: tauxAutoconsommationCollective, economiesParMembre, economiesCommunaute

## packages
interfaces | membres | equipements | reseau | marche | contrats | exceptions | simulation

## contraintes sujet à respecter
- >= 10 classes dans hiérarchie équipements
- Encapsulation stricte (attributs privés, validation métier dans setters/mises à jour)
- ISP: interfaces petites et spécifiques
- Chaque exception métier: dédiée, gérée, documentée (Javadoc)
- Transaction/flux dépassant capacité ZoneReseau -> statut REJETEE_RESEAU
