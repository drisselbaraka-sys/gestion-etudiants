# Gestion des étudiants — Atelier 7

[Déploiement Kubernetes, exercices et réponses](ATELIER-7.md)

![CI](https://github.com/drisselbaraka-sys/gestion-etudiants/actions/workflows/ci.yml/badge.svg)

## Lancer avec Docker Compose

Créer un fichier local `.env` à côté de `compose.yaml` avec les variables `POSTGRES_DB`, `POSTGRES_USER` et `POSTGRES_PASSWORD`. Choisir les valeurs à la première installation ou reprendre celles du volume existant. Exécuter `docker compose up --build` puis ouvrir http://localhost:8080. Pour un lancement Java hors Docker, configurer `DB_URL`, `DB_USERNAME` et `DB_PASSWORD`.

## Lancer les tests

Depuis le dossier contenant `pom.xml`, avec Java 21, Maven et Chrome installés, lancer dans PowerShell :

```powershell
mvn test
mvn test "-Dtest=!RunCucumberTest"
mvn test "-Dtest=RunCucumberTest"
mvn test "-Dtest=RunCucumberTest" "-Dcucumber.filter.tags=@ui" "-Dheadless=false"
Start-Process .\target\cucumber-report\cucumber.html
```

La première commande lance tout. Les trois suivantes sélectionnent respectivement JUnit, Cucumber, puis les scénarios d'interface avec Chrome visible. Le rapport HTML reflète la dernière exécution Cucumber. Une capture est jointe si un scénario web échoue après ouverture du navigateur.

Le profil `test` utilise H2 en mémoire. Chaque contexte dispose de sa propre base et chaque scénario repart avec une table vide. Le serveur de test choisit un port libre. PostgreSQL et Docker ne sont pas nécessaires. Le premier lancement peut télécharger un pilote Chrome.

## Couverture et exercices

- JUnit vérifie le démarrage, la génération des identifiants, la contrainte d'unicité et la suppression. H2 accélère les tests mais peut masquer une différence de dialecte, de collation ou de contraintes avec PostgreSQL.
- Les tests du repository ne vérifient ni les réponses HTTP ni la page. Les six cas API couvrent la création, le doublon, le nom vide, deux adresses invalides et la suppression par DELETE.
- Selenium vérifie dans Chrome l'ajout et les deux messages d'erreur. Pour un test intermittent, consulter la capture, contrôler les données résiduelles, attendre le résultat du fetch et vérifier les ressources du runner.
- Pour un public métier, préférer « Alors l'ajout est refusé car cette adresse est déjà utilisée » à une étape qui mentionne uniquement le code 409.

## Intégration continue

Une pull request vers `develop` ou `main` lance JUnit puis les tests d'acceptation si JUnit réussit. Cela évite de démarrer Chrome quand les tests rapides ont déjà détecté un problème. Le rapport est publié comme artefact `rapport-cucumber`, y compris en cas d'échec des scénarios.

Pour reproduire une régression sur une branche de travail, remplacer temporairement le message du doublon dans EtudiantController par « Email en double ». Les scénarios API et web doivent détecter l'écart. Retirer uniquement @NotBlank du nom permet aussi de vérifier le refus des noms vides. Restaurer chaque modification et relancer la suite.

Dans les règles de protection de main et develop, rendre obligatoires les contrôles « Tests unitaires et d'intégration » et « Tests d'acceptation (API et interface) ». Une fois la règle active, une régression détectée bloque la fusion jusqu'à correction.
