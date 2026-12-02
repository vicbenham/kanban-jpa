package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Statut;

/**
 * Projection JPQL (US-9) : nombre de tâches pour un statut.
 * Construit par la base avec « select new ... NombreParStatut(...) ».
 */
public record NombreParStatut(Statut statut, Long nombre) {
}
