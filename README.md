# kanban-jpa — tableau Kanban persistant (Spring Boot + JPA)

Application console de gestion de tâches en Kanban : des tâches passent de
`A_FAIRE` à `TERMINEE`, sont assignées à des personnes, rangées dans des projets,
commentées, et tout est enregistré en base avec JPA / Hibernate.

Spring Boot 4.1 · Java 17 · Spring Data JPA · H2 (fichier) ou PostgreSQL (Docker).

Tableau du projet : [GitHub Projects — Kanban JPA](https://github.com/users/vicbenham/projects/3)

## Équipe

| Membre | Contributions principales |
|---|---|
| Victor Benhamou | entités, services, projets, statistiques, menu, WIP, tri, PostgreSQL, N+1, tests |
| Sana | recherche par méthodes dérivées et en JPQL (US-4), historique des statuts (US-8) |
| Thomas Luton | commentaires (US-6) |

Rôles par jour :

| Jour | Product Owner | Scrum Master |
|---|---|---|
| Jour 1 | à compléter | à compléter |
| Jour 2 | à compléter | à compléter |
| Jour 3 | à compléter | à compléter |

## Lancer

    mvn spring-boot:run      (ou ▶ sur KanbanApplication dans IntelliJ)

Deux modes, choisis par la propriété `kanban.mode` (`application.properties`) :

| Mode | Ce qui s'exécute |
|---|---|
| `demo` (par défaut) | le scénario `DemoKanban`, un bloc par user story |
| `menu` | le menu console `MenuKanban` |

    mvn spring-boot:run -Dspring-boot.run.arguments=--kanban.mode=menu

Dans IntelliJ : Run > Edit Configurations > Program arguments : `--kanban.mode=menu`.

Le menu permet de lister, créer, faire avancer, assigner et rechercher des tâches
(laisser un critère vide pour l'ignorer), d'afficher les statistiques (option `6`,
avec une date au choix pour les retards), puis de quitter avec `0`. Une erreur
métier (transition interdite, id inconnu…) ou une saisie invalide affiche un
message et le menu continue.

Les données sont stockées dans une base H2 fichier (`data/kanban.mv.db`) : au
deuxième lancement, la démo affiche « Au démarrage : 4 tâche(s) enregistrée(s) »
et « statut conservé ». Pour repartir d'une base neuve : arrêter l'application et
supprimer `data/`.

Autres réglages :

| Option | Effet |
|---|---|
| `--spring.profiles.active=sql` | affiche les requêtes SQL envoyées par Hibernate |
| `--kanban.wip-max=3` | change la limite de tâches en cours par personne (2 par défaut) |

### Avec PostgreSQL (Docker)

H2 reste la base par défaut. Le profil `postgres` bascule sur un PostgreSQL lancé
par Docker (`docker-compose.yml`, exposé sur le port 5433 pour ne pas gêner un
PostgreSQL déjà installé sur le poste) :

    docker compose up -d
    mvn spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=postgres

Les tables sont créées au premier lancement (`ddl-auto=update`). Pour repartir
d'une base vide : `docker compose down -v`.

## Console H2

Application lancée (mode H2), ouvrir `http://localhost:8080/h2-console` :

| Champ | Valeur |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/kanban` |
| User Name | `sa` |
| Password | (vide) |

Des requêtes prêtes à l'emploi sont dans [docs/sprint-review.md](docs/sprint-review.md).

## Schéma des tables

```
utilisateur (id, nom, email UNIQUE)
     ▲ 1                      ▲ 1
     │ assigne_id (0..1)      │ utilisateur_id
     │ *                      │ *
tache (id, titre, description, priorite, statut, echeance, assigne_id, projet_id)
     │ *  ▲ 1            ▲ 1             ▲ 1
     │    │ tache_id      │ tache_id      │ tache_id
     ▼ 1  │ *             │ *             │ *
projet   tache_etiquettes  commentaire     changement_statut
(id,     (tache_id,        (id, texte,     (id, ancien_statut,
 nom)     etiquette)        date_creation,  nouveau_statut, date,
                            tache_id,       tache_id)
                            utilisateur_id)
```

| Relation | Mapping JPA | Côté base |
|---|---|---|
| Tâche → personne assignée | `@ManyToOne` (facultatif) | `tache.assigne_id` → `utilisateur` |
| Tâche → projet | `@ManyToOne` / `@OneToMany(mappedBy, cascade = ALL, orphanRemoval)` | `tache.projet_id` → `projet` |
| Tâche → étiquettes | `@ElementCollection` sur un `Set<String>` | table `tache_etiquettes`, unique (tache_id, etiquette) |
| Tâche → commentaires | `@OneToMany(mappedBy, cascade = ALL, orphanRemoval)` | `commentaire.tache_id` |
| Commentaire → auteur | `@ManyToOne` (obligatoire) | `commentaire.utilisateur_id` |
| Historique | `@ManyToOne` vers la tâche | `changement_statut.tache_id` |

`statut` et `priorite` sont stockés en texte (`@Enumerated(EnumType.STRING)`) :
ajouter une valeur à l'enum ne décale pas les données existantes.

## User stories terminées

| US | Contenu | Où le voir |
|---|---|---|
| US-1 | Persistance JPA, données de démo idempotentes, relance | bloc US-1 de la démo |
| US-2 | Créer, modifier, supprimer, faire avancer une tâche ; transitions interdites | bloc US-2, menu 2 et 3 |
| US-3 | Utilisateurs, email unique (insensible à la casse) | bloc US-3 |
| US-4 | Recherche : méthodes dérivées et JPQL multicritère | bloc US-4, menu 5 |
| US-5 | Projets, suppression en cascade | bloc US-5 |
| US-6 | Commentaires | bloc US-6 |
| US-7 | Menu console | `--kanban.mode=menu` |
| US-8 | Historique des changements de statut | bloc US-8 |
| US-9 | Statistiques calculées par la base (JPQL + record) | bloc US-9, menu 6 |
| US-10 | Limite de tâches en cours par personne (WIP) | bloc US-10 |
| US-11 | Tri et pagination | bloc US-11 |
| US-12 | PostgreSQL avec Docker | profil `postgres` |
| US-13 | Tests `@DataJpaTest` des repositories | `mvn test` |
| Bonus | N+1 corrigé avec `@EntityGraph` | `ChargementTachesTest` |

## Choix de conception

- **Couches** : `model` (entités et règles métier) → `repository` (Spring Data
  JPA) → `service` (cas d'usage, transactions) → `config` (démo et menu). Seuls
  les services utilisent les repositories ; la démo et le menu ne contiennent
  aucune règle.
- **Règles dans les entités** : `Tache.changerStatut` refuse `A_FAIRE → TERMINEE`
  et `TERMINEE → A_FAIRE`, les setters valident les champs obligatoires. Une
  tâche ne peut pas être dans un état invalide, quel que soit l'appelant.
- **Exceptions métier** : toutes héritent de `KanbanException` ; la démo et le
  menu les attrapent pour afficher le message.
- **Cascades** : un projet possède ses tâches, une tâche possède ses commentaires
  (`cascade = ALL`, `orphanRemoval`). L'historique n'est pas en cascade : les
  services le suppriment explicitement avant la tâche ou le projet.
- **Requêtes** : méthodes dérivées pour les cas simples, JPQL pour la recherche
  multicritère (paramètre `null` = critère ignoré) et les statistiques, projetées
  dans des records avec `select new`.
- **Patterns** : *Repository* (Spring Data), injection par constructeur,
  *Strategy* avec l'enum `TriTaches` (chaque valeur porte son `Sort`), activation
  conditionnelle de la démo ou du menu (`@ConditionalOnProperty`), profils Spring
  pour changer de base sans toucher au code.

## Tests

    mvn test

Les tests `@DataJpaTest` (base H2 en mémoire, une transaction annulée par test)
couvrent la recherche JPQL, les méthodes dérivées, les statistiques, le tri, la
pagination, la cascade de suppression d'un projet, l'unicité de l'email et le
nombre de requêtes SQL (N+1).

## Problème N+1 et @EntityGraph

Une tâche est liée à une personne (`assigne`), un projet et des étiquettes, tous
chargés avec la tâche. Avec un simple `findAll()`, Hibernate lance une requête
pour les tâches, puis une requête par personne, par projet et par liste
d'étiquettes : c'est le problème N+1.

Mesure dans `ChargementTachesTest` (statistiques Hibernate, 6 tâches assignées à
6 personnes différentes) :

| Chargement | Avant | Après |
|---|---|---|
| `findAll()` / `findAll(Sort)` | 14 requêtes | 1 requête |
| `findAll(Pageable)`, page de 4 | 11 requêtes | 3 requêtes |

Correction dans `TacheRepository` : `@EntityGraph(attributePaths = {"assigne",
"projet", "etiquettes"})` sur `findAll()` et `findAll(Sort)` charge tout avec des
jointures en une seule requête. Pour la pagination, on ne joint pas les étiquettes
(une jointure sur une collection obligerait Hibernate à paginer en mémoire) : la
page charge `assigne` et `projet` par jointure, puis `@BatchSize` sur les
étiquettes les récupère pour toute la page en une requête.

Pour voir les requêtes : `mvn spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=sql`.

## Ce qui n'a pas été fait

- **Tri par priorité en base** : la priorité est stockée en texte, donc un
  `ORDER BY priorite` trierait par ordre alphabétique (`BASSE, CRITIQUE, HAUTE,
  MOYENNE`). Le tri par priorité reste fait en Java (`Tache.ORDRE_NATUREL`) dans
  `lister()`.
- **Projets et commentaires dans le menu** : ils sont montrés par la démo, le menu
  se limite aux actions demandées par US-7, plus les statistiques.
- **Tests des services** : seuls les repositories sont testés ; les règles des
  services (WIP, transitions) sont vérifiées par la démo.
- **Migrations de schéma** (Flyway / Liquibase) : le schéma est créé par
  `ddl-auto=update`, suffisant pour le projet mais pas pour une vraie production.
