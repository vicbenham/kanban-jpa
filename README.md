# kanban-jpa — projet de départ du TP 2 (persistance JPA)

Spring Boot 4.1 / Java 17. Ce projet contient le code du jour 1 (model,
repository, exception, Statistiques), organisé en couches Spring :

    config/       DemoKanban (scénario, données de démo créées si la base est vide)
    service/      TacheService, UtilisateurService, Statistiques
    repository/   TacheRepository, UtilisateurRepository (Spring Data JPA)
    model/        entités Tache, Utilisateur ; enums Statut, Priorite
    exception/    exceptions métier

## Lancer
    mvn spring-boot:run      (ou ▶ sur KanbanApplication dans IntelliJ)

Le scénario de DemoKanban s'affiche dans la console. Les données sont stockées
dans une base H2 fichier (`data/kanban.mv.db`) : au deuxième lancement, la
console affiche « Au démarrage : 3 tâche(s) enregistrée(s) ».
Pour repartir d'une base neuve : arrêter l'application et supprimer `data/`.
