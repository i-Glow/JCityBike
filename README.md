# JCityBike

JCityBike est une application de location de vélos sur carte à puce Java Card. Elle permet de louer des vélos classiques ou électriques, de souscrire un abonnement, de gérer un solde prépayé et de sécuriser les opérations sensibles. Un terminal Java en mode console communique avec l'applet par des commandes APDU via une connexion TCP au simulateur Java Card.

## Fonctionnalités

- Emprunter et restituer un vélo (une seule location simultanée par carte).
- Souscrire un abonnement de 30 jours comprenant les locations de vélos classiques et deux locations de vélos électriques.
- Recharger et consulter le solde.
- Suspendre la carte lorsqu'un vélo est restitué un autre jour que celui de son emprunt.
- Bloquer la carte après trois tentatives de PIN incorrectes et la débloquer à l'aide du PUK.
- Faire expirer la carte après cinq tentatives de PUK incorrectes ou 20 utilisations comptabilisées.
- Consulter l'état interne de la carte grâce à une commande de débogage.

## Structure

```text
jcitybike/
  JCityBikeApplet.java  # Réception, routage et réponses APDU
  BikeCard.java         # Règles métier et gestion des utilisations
  CardSecurity.java     # PIN, PUK et état de la carte
  CardDate.java         # Encodage et comparaison des dates
  CardProtocol.java     # Constantes communes du protocole
terminal/
  Terminal.java        # Point d'entrée et gestion du menu
  CardClient.java      # Connexion au simulateur et échanges APDU
  TerminalData.java    # Construction des données des commandes
  TerminalUI.java      # Saisie et affichage dans la console
```

L'applet s'exécute dans l'environnement Java Card, tandis que le terminal s'exécute sur une JVM classique. Le terminal transmet les commandes à l'applet, qui conserve l'état de la carte et applique les règles métier.

## Prérequis

- JDK 1.8 (Java 8).
- SDK Java Card 2.2.2.
- Simulateur JCWDE (`jcwde`), accessible depuis le terminal système.
- Bibliothèque Java Card API et bibliothèque APDU I/O (`com.sun.javacard.apduio`).
- Eclipse ou un outil de compilation Java équivalent.

## Installation et exécution

### 1. Compiler le projet

Configurer le projet `JCityBike` avec le JDK 1.8 et les bibliothèques du SDK Java Card 2.2.2, puis compiler les packages `jcitybike` et `terminal`. Les classes compilées doivent être disponibles dans le répertoire `bin`.

Ainsi qu'un fichier `jcitybike.txt` dans `<path-to-project>/JCityBike/bin` contenant:

```txt
jcitybike.JCityBikeApplet 0x01:0x02:0x03:0x04:0x05:0x06:0x07:0x08:0x09:0x00:0x00
```

### 2. Démarrer le simulateur JCWDE

Depuis un terminal système, se placer dans le répertoire `bin` du projet :

```bash
cd <path-to-project>/JCityBike/bin
```

Remplacer `<path-to-project>` par le chemin réel du projet, puis exécuter :

```bash
jcwde jcitybike.txt
```

Le fichier `jcitybike.txt` doit être disponible dans ce répertoire et référencer l'applet `jcitybike.JCityBikeApplet`. L'AID de l'instance doit correspondre à celui utilisé par le terminal :

```text
01 02 03 04 05 06 07 08 09 00 00
```

JCWDE écoute sur le port TCP `9025`. Cette simulation utilise directement les classes Java compilées : il n'est pas nécessaire de générer un fichier CAP pour ce mode de lancement.

La simulation ne conserve pas l'état de la carte entre deux démarrages de JCWDE. Pour repartir d'un état initial, arrêter puis relancer le simulateur.

### 3. Lancer le terminal

En laissant JCWDE en cours d'exécution, lancer la classe `terminal.Terminal` qu'application Java, avec le JDK 1.8 et la bibliothèque APDU I/O dans le classpath.

Le terminal se connecte automatiquement à `localhost:9025`, met la carte sous tension et sélectionne l'applet.

### 4. Utiliser le menu

| Option | Action                                            |
| ------ | ------------------------------------------------- |
| 1      | Emprunter un vélo (0 : classique, 1 : électrique) |
| 2      | Restituer un vélo                                 |
| 3      | Acheter un abonnement mensuel                     |
| 4      | Recharger le solde avec le PIN                    |
| 5      | Consulter le solde                                |
| 6      | Lever la suspension avec le PUK                   |
| 7      | Débloquer la carte avec le PUK                    |
| 8      | Debug : afficher l'état de la carte               |
| 9      | Test : Restituer un vélo en retard (1 jour)       |
| 10     | Quitter                                           |

## Configuration initiale de la carte

| Paramètre                      | Valeur                                |
| ------------------------------ | ------------------------------------- |
| Solde initial                  | 2 €                                   |
| Solde maximal                  | 50 €                                  |
| Recharge maximale              | 20 €                                  |
| Location classique             | 1 € sans abonnement valide            |
| Location électrique            | 2 € si non comprise dans l'abonnement |
| Prix de l'abonnement           | 10 €                                  |
| Locations électriques incluses | 2 par abonnement                      |
| Nombre initial d'utilisations  | 20                                    |
| PIN par défaut                 | `1234` (3 tentatives)                 |
| PUK par défaut                 | `123456` (5 tentatives)               |

Les codes par défaut sont réservés aux tests pédagogiques.

## Cycle de vie de la carte

La carte peut être active, suspendue, bloquée ou expirée. Une restitution tardive suspend une carte active. L'épuisement des tentatives de PIN bloque la carte ; un PUK correct permet de la débloquer ou de lever une suspension. L'épuisement des tentatives de PUK entraîne son expiration définitive.

Chaque commande métier reconnue et correctement reçue, y compris la consultation du solde et les opérations métier échouées, consomme une utilisation. La sélection de l'applet, les commandes malformées ou non prises en charge et le débogage ne sont pas comptabilisés. La vingtième opération s'exécute normalement, puis la carte expire. Les opérations métier suivantes sont refusées. Le débogage reste accessible.

## Protocole APDU

CLA de l'application : `B0`. P1 et P2 : `00`.

| INS  | Opération           | Octets en entrée | Octets en réponse (succès) |
| ---- | ------------------- | ---------------: | -------------------------: |
| `01` | Emprunter           |               18 |                          0 |
| `02` | Restituer           |               18 |                          0 |
| `03` | Souscrire           |               18 |                          0 |
| `04` | Recharger           |               18 |                          0 |
| `05` | Consulter le solde  |                0 |                          1 |
| `06` | Lever la suspension |               18 |                          0 |
| `07` | Débloquer           |               18 |                          0 |
| `08` | Débogage            |                0 |                         19 |

### Structure des données entrantes

| Offset | Taille (octets) | Champ                          |
| -----: | --------------: | ------------------------------ |
|      0 |               1 | Année (00–99, de 2000 à 2099)  |
|      1 |               2 | Jour de l'année (1–365/366)    |
|      3 |               2 | Minutes depuis minuit (0–1439) |
|      5 |               1 | Type de vélo (0-1)             |
|      6 |               1 | Identifiant du vélo (1–255)    |
|      7 |               1 | Montant de la recharge (1-20)  |
|      8 |               4 | PIN (0000-9999)                |
|     12 |               6 | PUK (000000-999999)            |

Les valeurs sur plusieurs octets sont encodées en big-endian. Les chiffres du PIN et du PUK sont représentés par des octets numériques.

### Réponse de débogage

| Offset | Champ                                                      |
| ------ | ---------------------------------------------------------- |
| 0      | État (0 : active, 1 : suspendue, 2 : bloquée, 3 : expirée) |
| 1      | Solde                                                      |
| 2      | Utilisations restantes                                     |
| 3      | Locations électriques restantes enregistrées               |
| 4      | Tentatives PIN restantes                                   |
| 5      | Tentatives PUK restantes                                   |
| 6      | Identifiant du vélo loué (0 : aucun)                       |
| 7      | Indicateur de présence d'une date d'abonnement             |
| 8–12   | Date du dernier abonnement                                 |
| 13     | Indicateur de présence d'une date de location              |
| 14–18  | Date de location                                           |

Les dates utilisent le même encodage sur cinq octets que les commandes entrantes. Le nombre de locations électriques affiché correspond à la valeur enregistrée, sans recalcul de la validité de l'abonnement.

### Codes de retour

| SW     | Signification                                 |
| ------ | --------------------------------------------- |
| `9000` | Succès                                        |
| `9C01` | Carte expirée                                 |
| `9C02` | Carte suspendue                               |
| `9C03` | Carte bloquée                                 |
| `9C04` | Vélo déjà loué                                |
| `9C05` | Carte suspendue après une restitution tardive |
| `9C06` | Aucun vélo à restituer                        |
| `9C07` | Solde insuffisant                             |
| `9C08` | PIN incorrect                                 |
| `9C09` | PUK incorrect                                 |
| `6700` | Longueur des données incorrecte               |
| `6A80` | Données invalides                             |
| `6985` | Conditions non satisfaites                    |
| `6D00` | Instruction non prise en charge               |
| `6E00` | CLA non prise en charge                       |
| `6F00` | Erreur interne de la carte                    |

## Scénario de test

1. Sur une carte nouvellement installée, sélectionner l'option 8 et vérifier le solde initial et le nombre d'utilisations disponibles.
2. Recharger 10 € avec le PIN `1234`.
3. Acheter un abonnement mensuel.
4. Emprunter un vélo électrique.
5. Restituer le vélo le même jour.
6. Afficher l'état de la carte : le solde attendu est de 2 €, il reste une location électrique incluse et 16 utilisations, et aucun vélo n'est loué.
7. Emprunter un vélo.
8. Restituer le vélo en retard.
9. Afficher l'état de la carte : la carte est suspendu.
10. Débloquer la carte avec le code PUK `123456`.
11. Echec : la carte est suspendu et n'est pas bloqué.
12. Lever la suspension avec le code PUK `123456`.
13. Recharger la carte avec un code PIN incorrecte (qui n'est pas `1234`) 3 fois.
14. Afficher l'état de la carte : la carte est bloqué.
15. Débloquer la carte avec le code PUK `123456`.
16. Epuiser les utilisations de la carte pour la faire expirer en consultant le sode.
17. Vérifier par le débogage que la carte est expirée et qu'il ne reste aucune utilisation.
18. Consulter de nouveau le solde : le code `9C01` doit être retourné.

## Limites et améliorations possibles

- L'historique des transactions et l'affichage dynamique du menu selon l'état de la carte ne sont pas implémentés.
- Le débogage et les codes par défaut sont destinés à la simulation, et non à la production.
