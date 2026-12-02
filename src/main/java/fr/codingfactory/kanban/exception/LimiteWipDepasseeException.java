package fr.codingfactory.kanban.exception;

public class LimiteWipDepasseeException extends KanbanException {
    public LimiteWipDepasseeException(String nom, int limite) {
        super(nom + " a déjà " + limite + " tâche(s) en cours (limite WIP)");
    }
}
