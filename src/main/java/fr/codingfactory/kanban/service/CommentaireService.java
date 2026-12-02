package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.model.Commentaire;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.CommentaireRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentaireService {

    private final CommentaireRepository commentaires;
    private final UtilisateurService utilisateurs;
    private final TacheService taches;

    public CommentaireService(CommentaireRepository commentaires, UtilisateurService utilisateurs,
                              TacheService taches) {
        this.commentaires = commentaires;
        this.utilisateurs = utilisateurs;
        this.taches = taches;
    }

    public Commentaire ajouterCommentaire(String texte, Long utilisateurId, Long tacheId) {
        Utilisateur utilisateur = utilisateurs.trouver(utilisateurId);
        Tache tache = taches.trouver(tacheId);
        return commentaires.save(new Commentaire(texte, utilisateur, tache));
    }

    public List<Commentaire> lister(Long tacheId) {
        taches.trouver(tacheId);
        return commentaires.findByTacheIdOrderByDateCreationAsc(tacheId);
    }
}
