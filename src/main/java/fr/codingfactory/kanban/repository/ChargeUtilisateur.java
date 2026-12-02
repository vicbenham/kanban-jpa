package fr.codingfactory.kanban.repository;

/**
 * Projection JPQL (US-9) : nombre de tâches non terminées d'une personne.
 * Construit par la base avec « select new ... ChargeUtilisateur(...) ».
 */
public record ChargeUtilisateur(String nom, Long nombreTaches) {
}
