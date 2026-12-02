package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Commentaire;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {
}
