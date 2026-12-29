# Sous-domaine Paiement : guide de démonstration

La conception (use case, langage ubiquitaire, éléments DDD) est dans [PLANIFICATION.md](PLANIFICATION.md).

## 1. Prérequis

À installer sur le PC avant de lancer l'application :

| Outil | Pourquoi | À savoir |
|---|---|---|
| **Java 21** (JDK) | Lancer les quatre services et Kafka | La variable `JAVA_HOME` doit indiquer son dossier |
| **Apache Kafka 4** | Paiement par virement | À extraire dans `C:\kafka` |
| **Un navigateur** | Interface graphique | Chrome, Edge ou Firefox |
| **Postman ou Bruno** | Envoyer les requêtes à la main | Un seul des deux suffit. Il est facultatif si vous utilisez l'interface |
| **Une connexion Internet** | Premier lancement seulement | Maven télécharge les bibliothèques |

Il n'y a rien d'autre à installer : Maven est fourni avec chaque service (`mvnw.cmd`), et la base de données H2 fonctionne en mémoire.

Pour vérifier Java, cette commande doit afficher la version 21 :

```powershell
& "$env:JAVA_HOME\bin\java.exe" -version
```

**Kafka vient d'être installé et n'a jamais été lancé ?** Préparez son dossier de données, une seule fois :

```powershell
$id = C:\kafka\bin\windows\kafka-storage.bat random-uuid | Select-Object -Last 1; C:\kafka\bin\windows\kafka-storage.bat format --standalone -t $id -c C:\kafka\config\server.properties
```

## 2. Services et ports

| Service | Rôle | Protocole | Port |
|---|---|---|---|
| `paiement-service` (service commun) | Point d'entrée unique, suit chaque paiement | REST | 8080 |
| `espece-service` | Paiement en espèces | REST | 8083 |
| `carte-service` | Paiement par carte | gRPC | 9090 |
| `virement-service` | Paiement par virement | Kafka | aucun |
| Kafka | Messages entre les services | | 9092 |

Ces ports doivent être libres.

## 3. Lancer l'application

Ouvrez cinq terminaux PowerShell dans le dossier `devacancee`, et suivez cet ordre.

### Étape 1 : lancer Kafka

```powershell
.\demarrer-kafka.cmd
```

Attendez la ligne `Kafka Server started`, et laissez la fenêtre ouverte. Utilisez toujours ce fichier : il désactive les nettoyages internes qui arrêtent Kafka sous Windows. Si Kafka tourne déjà, il le dit et ne lance rien.

### Étape 2 : lancer les quatre services

Une commande par terminal :

```powershell
cd carte-service; .\mvnw.cmd spring-boot:run
```

```powershell
cd espece-service; .\mvnw.cmd spring-boot:run
```

```powershell
cd virement-service; .\mvnw.cmd spring-boot:run
```

```powershell
cd paiement-service; .\mvnw.cmd spring-boot:run
```

Un service est prêt quand il affiche `Started …ServiceApplication`. Les topics Kafka sont créés automatiquement.

### Étape 3 : ouvrir l'interface graphique

Ouvrez <http://localhost:8080> dans le navigateur. N'ouvrez pas `index.html` par un double-clic : la page doit venir de `paiement-service`.

- **Payer** : créez le paiement, choisissez le type, remplissez les champs, puis confirmez.
- **Suivre une commande** : retrouvez les paiements d'une commande et leurs tentatives.

### Autre possibilité : Postman ou Bruno

Les deux contiennent les mêmes requêtes. Choisissez celui que vous avez :

- **Postman** : **Import**, puis le fichier `postman/paiement.postman_collection.json`.
- **Bruno** : **Open Collection**, puis le dossier `bruno`.

Envoyez les requêtes d'un dossier dans l'ordre.

## 4. Tests : quoi saisir

Pour chaque test, créez un paiement de **120 TND** avec un nouveau numéro de commande. Le titulaire ou le payeur est toujours `Client Test`. Pour toutes les cartes, l'expiration est `12/2030` et le CVV `123`.

| N° | Type | À saisir | Résultat attendu |
|---|---|---|---|
| 1 | Espèces | Montant remis : `150` | `ACCEPTE`, monnaie rendue 30 TND, reçu créé |
| 2 | Espèces | Montant remis : `100` | `REFUSE`, `MONTANT_INSUFFISANT` |
| 3 | Carte | Numéro : `4242424242424242` | `ACCEPTE` |
| 4 | Carte | Numéro : `4000000000009995` | `REFUSE`, `SOLDE_INSUFFISANT` |
| 5 | Carte | Numéro : `4242424242424241` | Erreur 400, le numéro est invalide (contrôle de Luhn) |
| 6 | Carte, puis espèces | Numéro : `4000000000000002`, puis montant remis : `120` | `REFUSE` avec `CARTE_BLOQUEE`, puis `ACCEPTE`. Deux tentatives enregistrées |
| 7 | Virement | IBAN : `TN5910006035183598478831` | `EN_VERIFICATION`, puis `ACCEPTE` après 5 secondes environ |
| 8 | Virement | IBAN : `TN1408006000671012345678` | `EN_VERIFICATION`, puis `REFUSE` avec `SOLDE_INSUFFISANT` |
| 9 | Carte, `carte-service` arrêté | Numéro : `4242424242424242`. Relancez ensuite `carte-service` et confirmez à nouveau | Erreur 503, puis `ACCEPTE` avec une seule autorisation |
| 10 | Virement confirmé deux fois en moins de 5 secondes (Postman ou Bruno) | IBAN : `TN5910006035183598478831` | Un seul ordre de virement créé, puis `ACCEPTE` |

Ces numéros sont fictifs. Ne saisissez jamais une vraie carte ou un vrai compte.
