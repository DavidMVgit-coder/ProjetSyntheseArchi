# ProjetSyntheseArchi

Projet sur D&D pour architecture logicielle.

API REST développée en Java avec **Jersey (JAX-RS)**. Elle gère des héros, des
comptes joueurs, des lobbies et des parties. Toutes les données sont conservées en mémoire et
sont perdues lorsque le serveur est arrêté.

Le code est découpé en modules (`hero`, `player`, `lobby`, `game`, `item`), chacun
organisé en couches `domain`, `application`, `infrastructure` et `api`.

## Prérequis

- JDK 21
- Maven

L'API utilise Jersey (Jakarta REST), le serveur HTTP Grizzly et Jackson pour le JSON.
Ces dépendances sont gérées par Maven.

## Lancement de l'API

Compiler le projet et exécuter les tests :

```bash
mvn clean verify
```

Lancer l'API à la racine du projet :

```bash
mvn compile exec:java
```

Le serveur utilise HTTP/1.1 et écoute sur `http://localhost:8080/`. Utiliser `Ctrl+C` pour l'arrêter.
Pour un client Java `HttpClient`, sélectionner `HttpClient.Version.HTTP_1_1` ;
la négociation HTTP/2 n'est pas prise en charge par cette configuration.

Dans IntelliJ IDEA, ouvrir le fichier `pom.xml` avec **File > Open**, puis choisir
**Open as Project** pour charger le projet Maven. Sélectionner un JDK 21 pour le
projet et pour le lancement des tâches Maven.

## Endpoints disponibles

| Méthode | Endpoint | Description |
|---|---|---|
| POST | `/heroes` | Créer un nouveau héros (joueur authentifié) |
| GET | `/heroes/{id}` | Consulter un héros à partir de son identifiant |
| POST | `/heroes/{heroId}/item-uses` | Boire une potion de soin (joueur authentifié) |
| GET | `/equipment` | Consulter la liste des équipements disponibles |
| POST | `/players` | Créer un compte joueur |
| GET | `/players/{playerId}` | Consulter son propre profil (joueur authentifié) |
| POST | `/lobbies` | Créer un lobby (joueur authentifié) |
| DELETE | `/lobbies/{lobbyId}/players/{playerId}` | Quitter un lobby (joueur authentifié) |
| POST | `/lobbies/{lobbyId}/game` | Lancer la partie du lobby (hôte authentifié) |

## Format des erreurs

Toutes les erreurs ont le même format JSON :

```json
{
  "timestamp": "2026-11-26T21:30:36.863Z",
  "status": 400,
  "code": "INVALID_REQUEST",
  "message": "La caractéristique STRENGTH doit être comprise entre 3 et 18 (valeur reçue : 25).",
  "path": "/heroes"
}
```

Un corps JSON mal formé donne `400 INVALID_REQUEST`.

# Héros

## Création d'un héros

**Requête :**

```http
POST /heroes
Authorization: Bearer <jeton>
Content-Type: application/json
```

```json
{
  "name": "Aria",
  "species": "ELF",
  "heroClass": "RANGER",
  "abilities": {
    "strength": 10,
    "dexterity": 15,
    "constitution": 12,
    "intelligence": 13,
    "wisdom": 14,
    "charisma": 11
  }
}
```

**Réponse attendue :**

```http
HTTP/1.1 201 Created
Location: http://localhost:8080/heroes/550e8400-e29b-41d4-a716-446655440000
Content-Type: application/json
```

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Aria",
  "species": "ELF",
  "heroClass": "RANGER",
  "level": 1,
  "experience": 0,
  "armorClass": 14,
  "currentHitPoints": 11,
  "maxHitPoints": 11,
  "currentMana": 0,
  "maxMana": 0,
  "weaponId": "bow",
  "armorId": "leather-armor",
  "inventory": ["bow", "leather-armor"],
  "characteristics": {
    "STRENGTH": 10,
    "DEXTERITY": 17,
    "CONSTITUTION": 12,
    "INTELLIGENCE": 14,
    "WISDOM": 14,
    "CHARISMA": 11
  }
}
```

L'identifiant est un UUID généré à la création. Le héros appartient au joueur authentifié.

Règles de validation :

- le nom contient de 2 à 30 caractères, uniquement des lettres et des espaces
  simples, sans espace au début ni à la fin ; il doit être unique ;
- les espèces et classes acceptent les noms des enums du domaine, sans tenir
  compte de la casse : `HUMAN`, `ELF`, `DWARF`, `ORC` pour les espèces ;
  `WARRIOR`, `RANGER` pour les classes à la création ;
- les six caractéristiques sont obligatoires dans l'objet `abilities` ;
- chaque caractéristique est comprise entre 3 et 18 avant le bonus d'espèce ;
- l'unicité du nom ne tient pas compte de la casse (`Thorin` et `thorin` sont
  le même nom), même entre deux joueurs.

Équipement de départ, ajouté à l'inventaire et équipé automatiquement :

| Classe | Arme | Armure |
|---|---|---|
| `WARRIOR` | `longsword` | `chain-mail` |
| `RANGER` | `bow` | `leather-armor` |

| Situation | Statut HTTP | Code d'erreur |
|---|---|---|
| Donnée absente ou invalide | `400` | `INVALID_REQUEST` |
| Joueur non authentifié | `401` | `NOT_AUTHENTICATED` |
| Nom déjà utilisé par un autre héros | `409` | `HERO_ALREADY_EXISTS` |

## Consultation d'un héros

**Requête :**

```http
GET /heroes/550e8400-e29b-41d4-a716-446655440000
```

**Réponse attendue :** `200 OK` avec le même corps que lors de la création.

| Situation | Statut HTTP | Code d'erreur |
|---|---|---|
| Identifiant qui n'est pas un UUID | `400` | `INVALID_REQUEST` |
| Aucun héros avec cet identifiant | `404` | `HERO_NOT_FOUND` |

## Utiliser une potion de soin

`POST /heroes/{heroId}/item-uses` fait boire au héros une potion de son
inventaire. L'identité du joueur vient du contexte d'authentification.

```json
{ "equipmentId": "healing-potion" }
```

Réponse `200 OK`, avec le nombre de points de vie réellement récupérés :

```json
{
  "equipmentId": "healing-potion",
  "healed": 6,
  "hitPoints": { "current": 13, "max": 15 }
}
```

Règles :

- la potion rend 2d4 + 2 points de vie, soit de 4 à 10 ;
- le soin ne dépasse jamais le maximum de points de vie : le surplus est perdu ;
- la potion disparaît de l'inventaire après usage, même si une partie du soin est perdue ;
- un héros encore debout peut boire une potion à tout moment, même pendant une partie ;
- un héros éliminé d'une partie en cours ne peut pas boire de potion avant la fin de la partie ;
- une arme ou une armure ne s'utilise pas.

| Situation | Statut HTTP | Code d'erreur |
|---|---|---|
| Équipement absent de la requête | `400` | `INVALID_REQUEST` |
| Identité authentifiée absente ou inexploitable | `401` | `AUTHENTICATION_REQUIRED` |
| Héros d'un autre joueur | `403` | `FORBIDDEN` |
| Héros inexistant | `404` | `HERO_NOT_FOUND` |
| Équipement absent du catalogue | `404` | `EQUIPMENT_NOT_FOUND` |
| Héros éliminé d'une partie en cours | `409` | `HERO_OUT_OF_COMBAT` |
| Le héros ne possède pas cet équipement | `409` | `ITEM_NOT_IN_INVENTORY` |
| L'équipement ne s'utilise pas (arme, armure) | `422` | `ITEM_NOT_USABLE` |

## Expérience et niveaux (H4)

Il n'existe aucune route pour gagner de l'expérience : un joueur ne peut pas en donner lui-même à son héros.
Le gain se produit uniquement quand un héros élimine un adversaire (attaque, story H9), via
`GainExperienceUseCase.rewardElimination(heroId)`.

- Une élimination rapporte **300 points d'expérience**, ajoutés immédiatement et jamais perdus.
- Seuils de niveau (expérience totale) : niveau 2 = 300, niveau 3 = 900, niveau 4 = 2 700, niveau 5 = 6 500.
- Le niveau 5 est le maximum ; l'expérience continue de s'accumuler au-delà.
- À chaque niveau gagné, les PV maximum augmentent de `PV de base de la classe / 2 + modificateur de Constitution`
  (minimum 1). Les PV actuels augmentent du même montant, même en pleine partie.
- Le niveau, l'expérience et les PV à jour se lisent dans la fiche du héros (`GET /heroes/{id}`).

# Équipements

`GET /equipment` renvoie le catalogue des équipements disponibles sous forme de tableau JSON avec le statut `200 OK`.

Extrait d'une réponse (un équipement de chaque type)

```json
[
  { "id": "longsword", "name": "Épée longue", "type": "WEAPON", "damageDie": "1d8", "ability": "STRENGTH" },
  { "id": "leather-armor", "name": "Armure de cuir", "type": "ARMOR", "category": "LIGHT",
    "baseArmorClass": 11, "ability": "DEXTERITY" },
  { "id": "healing-potion", "name": "Potion de soin", "type": "POTION", "healing": "2d4 + 2" }
]
```

Le champ `id` correspond à l'identifiant utilisé pour équiper ou utiliser un objet. Le champ `type` vaut `WEAPON`, `ARMOR` ou `POTION`.

| Type | Champs supplémentaires |
|---|---|
| `WEAPON` | `damageDie` (dé de dégâts) et `ability` (caractéristique utilisée pour attaquer) |
| `ARMOR` | `category` (`LIGHT` ou `HEAVY`), `baseArmorClass` et `ability` (caractéristique dont le modificateur s'ajoute, `null` si rien ne s'ajoute) |
| `POTION` | `healing` (soin rendu) |

Le catalogue contient six armes (épée longue, hache, masse, dague, arc, bâton), deux armures (cuir, mailles) et la potion de soin. Les poings n'en font pas partie. Le catalogue est rempli au démarrage et aucune route ne permet de le modifier. Un catalogue vide donne `200 OK` avec `[]`.

# Joueurs

## Création d'un compte

`POST /players` crée un compte sans authentification préalable.

```json
{
  "pseudonym": "Aria",
  "email": "aria@mail.com",
  "password": "dragon-2026"
}
```

Réponse `201 Created`, avec l'URL du joueur dans l'en-tête `Location`. Le mot de
passe n'est jamais renvoyé ; il est stocké haché avec Argon2.

```json
{
  "id": "5174e1a0-4b78-3b22-82db-ec7a316e4725",
  "pseudonym": "Aria",
  "email": "aria@mail.com"
}
```

Règles de validation :

- le pseudonyme contient de 3 à 20 lettres, chiffres ou `_` ;
- le courriel doit être une adresse valide d'au plus 254 caractères ;
- le mot de passe contient au moins 8 caractères ;
- le pseudonyme et le courriel sont uniques, sans tenir compte de la casse.

| Situation | Statut HTTP | Code d'erreur |
|---|---|---|
| Donnée absente ou invalide | `400` | `INVALID_REQUEST` |
| Pseudonyme déjà utilisé | `409` | `PSEUDONYM_TAKEN` |
| Courriel déjà utilisé | `409` | `EMAIL_TAKEN` |
| Mot de passe trop court | `422` | `PASSWORD_TOO_SHORT` |

## Consultation du profil

`GET /players/{playerId}` renvoie le profil du joueur connecté. Aucun corps de
requête : l'identité vient du contexte d'authentification (voir
« Raccordement à l'authentification »).

Réponse `200 OK`. Le mot de passe et son hachage ne sont jamais renvoyés.

```json
{
  "id": "5174e1a0-4b78-3b22-82db-ec7a316e4725",
  "pseudonym": "Aria",
  "email": "aria@mail.com"
}
```

Un joueur ne peut consulter que son propre profil. Demander un autre
identifiant donne toujours `403`, que ce joueur existe ou non : la route ne
révèle pas l'existence des autres comptes.

| Situation | Statut HTTP | Code d'erreur |
|---|---|---|
| Joueur non authentifié | `401` | `AUTHENTICATION_REQUIRED` |
| Profil d'un autre joueur | `403` | `FORBIDDEN` |
| Joueur authentifié sans compte | `404` | `PLAYER_NOT_FOUND` |

## Connexion

La ressource `SessionResource` (`POST /sessions`) et le cas d'utilisation
`LoginUseCase` existent, mais ne sont pas encore branchés dans
`ApiConfiguration` : il manque une implémentation de `TokenService`. Tant que ce
n'est pas fait, `POST /sessions` répond `404`.

Les erreurs de connexion sont déjà traduites par le gestionnaire d'erreurs :
`401 INVALID_CREDENTIALS` pour des identifiants invalides et
`400 INVALID_REQUEST` pour un courriel ou un mot de passe manquant.

# Lobbies

## Création d'un lobby

`POST /lobbies` crée un lobby pour le joueur authentifié. Aucun corps de requête
n'est nécessaire : l'identité de l'hôte vient du contexte d'authentification du
serveur. Les identifiants de joueurs sont distincts des identifiants de héros.

Le créateur devient l'hôte et l'unique membre du lobby. Le lobby est `OPEN`, sa
capacité est de 4 joueurs et il reste 3 places. Un joueur déjà membre d'un lobby
`OPEN` ne peut pas en créer un autre, même avec deux requêtes simultanées.

Exemple de réponse à une création authentifiée (`201 Created`) :

```json
{
  "id": "e31b7953-827c-4859-9224-7f2b16a5da59",
  "hostId": "8feadfd3-8280-4d70-8770-fc28c6641c22",
  "memberIds": ["8feadfd3-8280-4d70-8770-fc28c6641c22"],
  "capacity": 4,
  "availableSlots": 3,
  "status": "OPEN"
}
```

| Situation | Statut HTTP | Code d'erreur |
|---|---|---|
| Identité authentifiée absente ou inexploitable | `401` | `AUTHENTICATION_REQUIRED` |
| Joueur déjà membre d'un lobby ouvert | `409` | `PLAYER_ALREADY_IN_OPEN_LOBBY` |

## Quitter un lobby

`DELETE /lobbies/{lobbyId}/players/{playerId}` retire le joueur du lobby et
répond `204 No Content`. Un joueur ne peut retirer que lui-même.

Si l'hôte quitte le lobby, le membre suivant devient l'hôte. Quand le dernier
membre part, le lobby passe à `CLOSED`.

| Situation | Statut HTTP | Code d'erreur |
|---|---|---|
| Identité authentifiée absente ou inexploitable | `401` | `AUTHENTICATION_REQUIRED` |
| Tentative de retirer un autre joueur | `403` | `FORBIDDEN` |
| Lobby inexistant | `404` | `LOBBY_NOT_FOUND` |
| Joueur qui n'est pas membre du lobby | `404` | `PLAYER_NOT_IN_LOBBY` |
| Partie déjà commencée | `409` | `GAME_ALREADY_STARTED` |

## Lancer la partie

`POST /lobbies/{lobbyId}/game` lance la partie du lobby. Aucun corps de requête :
l'hôte est identifié par le contexte d'authentification.

Règles :

- seul l'hôte du lobby peut lancer la partie ;
- le lobby doit compter de 2 à 4 joueurs, et chaque membre doit avoir
  sélectionné un héros ;
- la partie regroupe exactement les héros sélectionnés, un par joueur, chacun
  pour soi : il n'y a pas d'équipes ;
- chaque héros commence la partie avec tous ses points de vie ;
- un lobby ne lance qu'une seule partie. Après le lancement, plus personne ne
  peut rejoindre le lobby, le quitter ou y changer de héros.

Réponse `201 Created`, avec l'URL de la partie dans l'en-tête `Location`
(`/games/g-1`). Les identifiants de parties suivent le format `g-<numéro>`.

```json
{
  "id": "g-1",
  "lobbyId": "e31b7953-827c-4859-9224-7f2b16a5da59",
  "status": "IN_PROGRESS",
  "participants": [
    {
      "playerId": "8feadfd3-8280-4d70-8770-fc28c6641c22",
      "heroId": "a2e0c815-d460-4a3f-84f9-a815fb503d66",
      "heroName": "Thorin",
      "currentHitPoints": 15,
      "maxHitPoints": 15
    },
    {
      "playerId": "a8bf2f4e-7551-4fb4-bddf-0ee2d921d101",
      "heroId": "555d31fe-6852-430b-9d6c-eccbbc83f618",
      "heroName": "Eldrin",
      "currentHitPoints": 8,
      "maxHitPoints": 8
    }
  ]
}
```

| Situation | Statut HTTP | Code d'erreur |
|---|---|---|
| Identité authentifiée absente ou inexploitable | `401` | `AUTHENTICATION_REQUIRED` |
| Le joueur n'est pas l'hôte | `403` | `NOT_HOST` |
| Lobby inexistant | `404` | `LOBBY_NOT_FOUND` |
| Un seul joueur dans le lobby | `409` | `NOT_ENOUGH_PLAYERS` |
| Un membre n'a pas sélectionné de héros | `409` | `PLAYERS_NOT_READY` |
| Partie déjà lancée | `409` | `GAME_ALREADY_STARTED` |

La consultation d'une partie (`GET /games/{id}`) n'est pas encore disponible :
l'URL renvoyée dans `Location` répond `404` tant qu'elle n'est pas implémentée.

## Raccordement à l'authentification

Les routes des lobbies, `POST /heroes/{heroId}/item-uses` et `GET /players/{playerId}` exigent une identité vérifiée. Un filtre Jersey devra
valider le jeton de connexion puis installer un `SecurityContext` dont
`getUserPrincipal().getName()` contient l'UUID du joueur connecté. Fournir un
`playerId` dans le JSON ou dans un en-tête ne suffit pas à s'authentifier.

Tant que ce filtre n'est pas branché, le serveur refuse ces routes avec `401`. Les tests HTTP utilisent un filtre réservé aux tests pour exercer les
cas authentifiés.
