# Atelier 7 — Kubernetes et livraison continue

[Pipeline](https://github.com/drisselbaraka-sys/gestion-etudiants/actions/workflows/ci.yml) · [Images GHCR](https://github.com/users/drisselbaraka-sys/packages/container/package/gestion-etudiants) · [Manifestes](k8s/)

## Déploiement local dans un profil dédié

Depuis la racine du dépôt avec Docker, Minikube et kubectl, exécuter les commandes PowerShell ci-dessous. Adapter la mémoire aux ressources de Docker Desktop. Pour un paquet GHCR privé, se connecter à GHCR avant le pull, ou utiliser l'image construite localement. Ne pas réutiliser la base Compose pour ces exercices.

```powershell
minikube start -p atelier7 --driver=docker --cpus=2 --memory=4096
kubectl --context atelier7 get nodes
kubectl --context atelier7 apply -f k8s/00-namespace.yaml
# Seulement à la première installation
$motDePasse = [guid]::NewGuid().ToString('N')
kubectl --context atelier7 -n etudiants create secret generic db-credentials --from-literal=POSTGRES_DB=universite --from-literal=POSTGRES_USER=appuser "--from-literal=POSTGRES_PASSWORD=$motDePasse"
$image = "ghcr.io/drisselbaraka-sys/gestion-etudiants:sha-$(git rev-parse HEAD)"
docker pull $image
minikube -p atelier7 image load $image
kubectl --context atelier7 apply -f k8s/10-db.yaml
(Get-Content -Raw k8s/20-web.yaml).Replace('ghcr.io/drisselbaraka-sys/gestion-etudiants:latest', $image) | kubectl --context atelier7 apply -f -
kubectl --context atelier7 -n etudiants rollout status statefulset/db --timeout=180s
kubectl --context atelier7 -n etudiants rollout status deployment/web --timeout=300s
kubectl --context atelier7 -n etudiants get all,pvc
kubectl --context atelier7 -n etudiants port-forward svc/web 8090:8080
```

Dans un autre terminal, lancer le scénario sur le site déployé. Il ajoute un étudiant unique et vérifie son affichage sans effacer la table.

```powershell
Invoke-RestMethod http://localhost:8090/actuator/health/readiness
mvn test "-Dtest=RunCucumberTest" "-Dcucumber.filter.tags=@smoke" "-Dapp.baseUrl=http://localhost:8090"
Invoke-RestMethod http://localhost:8090/api/etudiants
```

## Expériences sur le cluster de TP

Les commandes suivantes interrompent temporairement des pods du profil atelier7. Relancer le port-forward après remplacement du pod web sélectionné. Conserver les sorties avant et après chaque opération.

```powershell
function Invoke-AtelierKubectl { kubectl --context atelier7 -n etudiants @args }
Invoke-AtelierKubectl delete pod db-0
Invoke-AtelierKubectl rollout status statefulset/db --timeout=180s
Invoke-AtelierKubectl get pvc
Invoke-RestMethod http://localhost:8090/api/etudiants
Invoke-AtelierKubectl delete pod -l app=web
Invoke-AtelierKubectl scale deployment/web --replicas=3
Invoke-AtelierKubectl rollout status deployment/web --timeout=300s
Invoke-AtelierKubectl set image deployment/web web=ghcr.io/drisselbaraka-sys/gestion-etudiants:inexistant
Invoke-AtelierKubectl rollout status deployment/web --timeout=60s
Invoke-AtelierKubectl get pods
Invoke-AtelierKubectl rollout history deployment/web
Invoke-AtelierKubectl rollout undo deployment/web
Invoke-AtelierKubectl rollout status deployment/web --timeout=300s
Invoke-AtelierKubectl rollout history deployment/web
Invoke-AtelierKubectl scale statefulset/db --replicas=0
Invoke-AtelierKubectl wait --for=condition=Ready=false pod -l app=web --timeout=90s
Invoke-AtelierKubectl get endpointslices
Invoke-AtelierKubectl scale statefulset/db --replicas=1
Invoke-AtelierKubectl scale deployment/web --replicas=2
Invoke-AtelierKubectl rollout status deployment/web --timeout=300s
```

## Réponses

1. **Auto-réparation.** Le ReplicaSet du Deployment remplace le pod supprimé par un nouveau pod avec un autre identifiant. Docker lance le conteneur demandé. Kubernetes compare en permanence l'état observé au nombre de réplicas souhaité et corrige les écarts.
2. **Publication.** Le tag SHA identifie le commit testé et permet de retrouver sa version après un changement de latest. Une pull request exécute les tests sans droit de publication pour éviter de distribuer du code non validé.
3. **Stockage et santé.** Le StatefulSet associe db-0 à un volume stable. Les pods web sont interchangeables. La readiness retire du trafic les pods qui ne peuvent plus accéder à PostgreSQL. La liveness surveille le processus seul pour éviter de redémarrer tous les serveurs en cas de panne de base. Le Secret sépare le mot de passe des manifestes publics. Il faut restreindre son accès, car le base64 est réversible.
4. **Retour arrière.** Avec maxUnavailable à zéro et maxSurge à un, les pods disponibles restent actifs si le nouveau ne devient pas prêt. Le Deployment conserve les anciens ReplicaSets dans la limite de son historique. La commande rollout undo rétablit le modèle précédent dans une nouvelle révision. Par défaut, supprimer le StatefulSet conserve le PVC. Supprimer le PVC peut détruire le volume et les données selon la politique de récupération.
5. **Livraison.** La CI valide le code. La livraison continue produit une image traçable prête à déployer. Le déploiement automatique se limite ici au cluster de test éphémère. La production reste hors du pipeline. Les tests d'acceptation couvrent plusieurs règles métier avec H2. Le smoke test vérifie un parcours essentiel contre l'image publiée et PostgreSQL.

## Versions et diagnostic

Un tag Git v1.0.0 produit les tags GHCR 1.0.0 et sha-<commit>. Pour une évolution compatible du titre, préparer v1.1.0, charger les deux images dans Minikube puis utiliser set image et rollout undo. Sur un tag de version, le job release crée la page GitHub après la réussite du smoke test.

Pour diagnostiquer une mauvaise readiness, rechercher les événements Unhealthy dans describe pods. Une réponse HTTP 404 sur /actuator/inexistant maintient le pod hors service, puis rollout status atteint son délai. Restaurer /actuator/health/readiness et contrôler les endpoints. Ce comportement attendu doit être distingué du résultat d'une exécution réelle.
