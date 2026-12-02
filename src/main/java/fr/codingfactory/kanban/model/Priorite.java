package fr.codingfactory.kanban.model;

/**
 * Priorité d'une tâche. L'ordre de déclaration sert d'ordre naturel :
 * BASSE < MOYENNE < HAUTE < CRITIQUE.
 */
public enum Priorite {
    BASSE,
    MOYENNE,
    HAUTE,
    CRITIQUE
}
