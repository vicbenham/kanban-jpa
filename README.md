# kanban-jpa — projet de départ du TP 2 (persistance JPA)

Spring Boot 4.1 / Java 17. Ce projet contient le code du jour 1 (model,
repository, exception, Statistiques), organisé en couches Spring :

    config/       DemoKanban (scénario, données de démo créées si la base est vide),
                  MenuKanban (menu console)
    service/      TacheService, UtilisateurService, ProjetService, CommentaireService,
                  StatistiquesService
    repository/   TacheRepository, UtilisateurRepository (Spring Data JPA)
    model/        entités Tache, Utilisateur ; enums Statut, Priorite
    exception/    exceptions métier

## Lancer
    mvn spring-boot:run      (ou ▶ sur KanbanApplication dans IntelliJ)

Deux modes, choisis par la propriété `kanban.mode` (`application.properties`) :

| Mode | Ce qui s'exécute |
|---|---|
| `demo` (par défaut) | le scénario `DemoKanban`, qui montre chaque user story |
| `menu` | le menu console `MenuKanban` |

Lancer le menu sans modifier la configuration :

    mvn spring-boot:run -Dspring-boot.run.arguments=--kanban.mode=menu

Dans IntelliJ : Run > Edit Configurations > Program arguments : `--kanban.mode=menu`.

Le menu permet de lister, créer, faire avancer, assigner et rechercher des tâches
(laisser un critère vide pour l'ignorer), puis de quitter avec `0`. Une erreur
métier (transition interdite, id inconnu…) ou une saisie invalide affiche un
message et le menu continue.

Le scénario de DemoKanban s'affiche dans la console. Les données sont stockées
dans une base H2 fichier (`data/kanban.mv.db`) : au deuxième lancement, la
console affiche « Au démarrage : 3 tâche(s) enregistrée(s) ».
Pour repartir d'une base neuve : arrêter l'application et supprimer `data/`.

## Lancer avec PostgreSQL (Docker)

H2 reste la base par défaut. Le profil `postgres` bascule sur un PostgreSQL lancé
par Docker (`docker-compose.yml`, exposé sur le port 5433 pour ne pas gêner un
PostgreSQL déjà installé sur le poste) :

    docker compose up -d
    mvn spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=postgres

Les tables sont créées au premier lancement (`ddl-auto=update`). Pour repartir
d'une base vide : `docker compose down -v`.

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
