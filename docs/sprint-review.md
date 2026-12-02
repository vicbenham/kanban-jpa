# Sprint Review — déroulé (10 min)

## Avant de commencer

- Supprimer `data/` pour partir d'une base vide, puis lancer une première fois
  `mvn spring-boot:run` : les données de démo sont créées.
- Garder un second terminal ouvert pour le relancement.
- Ouvrir la console H2 dans le navigateur (voir plus bas), sans s'y connecter.

## Démo console (8 min)

Le scénario `DemoKanban` affiche un bloc titré par user story (`===== US-n : ... =====`).

| Temps | Ce qu'on montre | Où le voir |
|---|---|---|
| 0:00 | Lancement, création des données si la base est vide | bloc US-1 |
| 1:00 | Créer, modifier une tâche, titre vide refusé | bloc US-2 |
| 2:00 | Transition interdite A_FAIRE -> TERMINEE, id inconnu | bloc US-2 |
| 2:30 | Utilisateurs : email en double refusé (casse différente) | bloc US-3 |
| 3:00 | Faire avancer et assigner au clavier | `--kanban.mode=menu`, choix 3 et 4 |
| 4:00 | Rechercher : méthodes dérivées et JPQL multicritère | bloc US-4, menu choix 5 |
| 5:00 | Projets, suppression en cascade, commentaires | blocs US-5 et US-6 |
| 6:00 | Historique, statistiques, limite WIP refusée | blocs US-8, US-9, US-10 |
| 7:00 | **Arrêter et relancer** : « Au démarrage : 4 tâche(s) », « statut conservé » | bloc US-1 du second lancement |

## Console H2 (2 min)

Application lancée, ouvrir `http://localhost:8080/h2-console` :
JDBC URL `jdbc:h2:file:./data/kanban`, utilisateur `sa`, mot de passe vide.

```sql
SELECT * FROM TACHE;

SELECT * FROM TACHE_ETIQUETTES;

SELECT t.ID, t.TITRE, t.STATUT, u.NOM AS ASSIGNE, p.NOM AS PROJET
FROM TACHE t
LEFT JOIN UTILISATEUR u ON u.ID = t.ASSIGNE_ID
LEFT JOIN PROJET p ON p.ID = t.PROJET_ID;

SELECT t.TITRE, c.ANCIEN_STATUT, c.NOUVEAU_STATUT, c.DATE
FROM CHANGEMENT_STATUT c
JOIN TACHE t ON t.ID = c.TACHE_ID
ORDER BY c.DATE;
```

Ce qu'on fait remarquer : les enums stockés en texte, la table d'étiquettes
séparée (`@ElementCollection`), les clés étrangères `ASSIGNE_ID` et `PROJET_ID`.

## Répartition de la parole (proposition)

| Partie | Qui |
|---|---|
| Démo console | Victor |
| Conception : couches, relations, cascades, N+1 | Victor |
| Base : console H2, recherche JPQL, historique | Sana |
| Commentaires et rétrospective | Thomas |

## Rétrospective Start / Stop / Continue (à compléter en équipe)

| Start | Stop | Continue |
|---|---|---|
| Lancer la démo avant chaque merge sur `master` | Pousser directement sur `master` sans relecture | Une branche et une pull request par ticket |
| Ajouter un test `@DataJpaTest` avec chaque requête JPQL | Laisser du code mort après un refactoring | Garder les règles métier dans les services et les entités |
| | | Messages de commit préfixés par l'US |
