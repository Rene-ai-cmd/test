# HautLesBas – Backend

Backend Java d'une plateforme de vente en ligne de chaussettes. Il gère l'inventaire des chaussettes et les ventes, et expose une API REST sur le port 8000.

## Prérequis

- JDK 25
- Maven 3.9 ou plus récent

## Compilation et lancement

Compiler le projet :

```bash
mvn clean compile
```

Lancer le serveur :

```bash
mvn exec:java -Dexec.mainClass=presentation.App
```

Le serveur écoute sur `http://localhost:8000`.

## Base de données

La base H2 est stockée dans le fichier `data/hautlesbas.mv.db`. Elle est créée automatiquement au premier lancement. Le dossier `data/` n'est pas versionné (voir `.gitignore`).

## Architecture

- `presentation` : serveur HTTP, handlers REST et traduction des erreurs en réponses HTTP
- `metier` : modèle (`Chaussette`, `Vente`), règles métier (`ServiceInventaire`, `ServiceVente`) et exception métier (`ErreurMetier`)
- `donnees` : accès à la base (DAO) et configuration du pool de connexions HikariCP

Les dépendances sont injectées par constructeur, dans le point d'entrée `App`.

## Modèle de données

**Chaussette**

| Champ | Type | Règles |
|---|---|---|
| `id` | entier | Attribué par la base |
| `taille` | texte | `petit`, `medium` ou `grand` |
| `couleur` | texte | Ne peut pas être vide |
| `tissu` | texte | Ne peut pas être vide |
| `prix` | nombre | Strictement positif |

**Vente**

| Champ | Type | Règles |
|---|---|---|
| `id` | entier | Attribué par la base |
| `date` | date (`AAAA-MM-JJ`) | Date du jour de la création, fixée par le serveur |
| `client` | texte | Ne peut pas être vide |
| `chaussettes` | liste | Peut être vide |
| `total` | nombre | Calculé à partir du prix des chaussettes |

Une chaussette est **vendue** lorsqu'elle est liée à une vente. Elle n'apparaît alors plus dans l'inventaire disponible, mais reste enregistrée en base. Annuler une vente remet ses chaussettes en stock.

## Routes

| Méthode | Chemin | Rôle | Succès |
|---|---|---|---|
| GET | `/chaussettes` | Liste les chaussettes disponibles. Filtres optionnels `couleur` et `taille`. | 200 |
| POST | `/chaussettes` | Ajoute une chaussette. | 201 |
| PUT | `/chaussettes/{id}` | Modifie une chaussette disponible. L'id ne peut pas être changé. | 200 |
| DELETE | `/chaussettes/{id}` | Supprime une chaussette disponible. | 200 (corps vide) |
| GET | `/ventes` | Liste toutes les ventes, avec leurs chaussettes. | 200 |
| POST | `/ventes` | Crée une vente avec au moins une chaussette disponible. | 201 |
| PATCH | `/ventes/{id}` | Ajoute des chaussettes disponibles à une vente existante. | 200 |
| DELETE | `/ventes/{id}` | Annule une vente. Ses chaussettes redeviennent disponibles. | 200 (corps vide) |

## Exemples de requêtes

Les identifiants dépendent de l'état de la base. Les exemples suivent une base vide, où la chaussette 1 est `rose, medium, 8.99` et la chaussette 2 est `bleu, grand, 4.25`.

### Ajouter une chaussette

`POST /chaussettes`

```bash
curl -i -X POST http://localhost:8000/chaussettes \
  -H "Content-Type: application/json" \
  -d '{"taille":"medium","couleur":"rose","tissu":"100% coton","prix":8.99}'
```

Réponse (201) :

```json
{"couleur":"rose","id":1,"prix":8.99,"taille":"medium","tissu":"100% coton"}
```

### Modifier une chaussette

`PUT /chaussettes/1`

```bash
curl -i -X PUT http://localhost:8000/chaussettes/1 \
  -H "Content-Type: application/json" \
  -d '{"taille":"medium","couleur":"beige","tissu":"100% coton","prix":7.50}'
```

Réponse (200) :

```json
{"couleur":"beige","id":1,"prix":7.5,"taille":"medium","tissu":"100% coton"}
```

### Supprimer une chaussette

`DELETE /chaussettes/1`

```bash
curl -i -X DELETE http://localhost:8000/chaussettes/1
```

Réponse (200), corps vide.

### Lister les chaussettes disponibles

`GET /chaussettes`

```bash
curl -i http://localhost:8000/chaussettes
```

Réponse (200) :

```json
[{"couleur":"rose","id":1,"prix":8.99,"taille":"medium","tissu":"100% coton"},{"couleur":"bleu","id":2,"prix":4.25,"taille":"grand","tissu":"97% coton, 3% spandex"}]
```

### Rechercher des chaussettes disponibles

`GET /chaussettes?couleur=rose&taille=medium`

```bash
curl -i "http://localhost:8000/chaussettes?couleur=rose&taille=medium"
```

Réponse (200) :

```json
[{"couleur":"rose","id":1,"prix":8.99,"taille":"medium","tissu":"100% coton"}]
```

### Créer une vente

`POST /ventes`

```bash
curl -i -X POST http://localhost:8000/ventes \
  -H "Content-Type: application/json" \
  -d '{"client":"Mr. Bean","chaussettes":[{"id":1},{"id":2}]}'
```

Réponse (201) :

```json
{"chaussettes":[{"couleur":"rose","id":1,"prix":8.99,"taille":"medium","tissu":"100% coton"},{"couleur":"bleu","id":2,"prix":4.25,"taille":"grand","tissu":"97% coton, 3% spandex"}],"client":"Mr. Bean","date":"2026-12-21","id":1,"total":13.24}
```

### Ajouter des chaussettes à une vente

`PATCH /ventes/1`

```bash
curl -i -X PATCH http://localhost:8000/ventes/1 \
  -H "Content-Type: application/json" \
  -d '{"chaussettes":[{"id":3}]}'
```

Réponse (200) : la vente complète, avec la nouvelle chaussette et le total mis à jour.

### Lister les ventes

`GET /ventes`

```bash
curl -i http://localhost:8000/ventes
```

Réponse (200) : la liste des ventes, sur le modèle de la réponse de création ci-dessus.

### Annuler une vente

`DELETE /ventes/1`

```bash
curl -i -X DELETE http://localhost:8000/ventes/1
```

Réponse (200), corps vide. Les chaussettes 1 et 2 réapparaissent dans `GET /chaussettes`.

## Codes d'erreur

Toute erreur renvoie un corps JSON de la forme `{"erreur":"message"}`.

| Code | Cas | Exemple de message |
|---|---|---|
| 400 | Donnée invalide (taille, couleur, tissu, prix, client, liste de chaussettes) | `taille non valide !` |
| 400 | Corps JSON mal formé | `Corps JSON invalide` |
| 400 | Identifiant non numérique dans le chemin | `Identifiant invalide : abc` |
| 400 | Liste de chaussettes vide ou avec un doublon | `Il faut au moins une chaussette` |
| 404 | Chaussette ou vente inexistante | `Chaussette introuvable (id 999)` |
| 404 | Chemin inconnu | `Ressource introuvable` |
| 405 | Méthode non autorisée sur la route | `Méthode non autorisée` |
| 409 | Chaussette déjà vendue | `Chaussette déjà vendue (id 1)` |
| 500 | Erreur interne (le détail est dans la console du serveur) | `Erreur interne du serveur` |

### Exemples

Vendre une chaussette déjà vendue :

```bash
curl -i -X POST http://localhost:8000/ventes \
  -H "Content-Type: application/json" \
  -d '{"client":"Bob","chaussettes":[{"id":1}]}'
```

Réponse (409) :

```json
{"erreur":"Chaussette déjà vendue (id 1)"}
```

Créer une chaussette avec une taille invalide :

```bash
curl -i -X POST http://localhost:8000/chaussettes \
  -H "Content-Type: application/json" \
  -d '{"taille":"xl","couleur":"rose","tissu":"coton","prix":5.0}'
```

Réponse (400) :

```json
{"erreur":"taille non valide !"}
```

Annuler une vente inexistante :

```bash
curl -i -X DELETE http://localhost:8000/ventes/999
```

Réponse (404) :

```json
{"erreur":"Vente introuvable (id 999)"}
```

## Diagramme de séquence

![Créer une vente](img/Diagramme.png)