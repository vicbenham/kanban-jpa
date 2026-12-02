package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.model.Commentaire;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.CommentaireRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import fr.codingfactory.kanban.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CommentaireService {

    private final CommentaireRepository commentaireRepository;

    private final UtilisateurRepository utilisateurRepository;
    private final TacheRepository tacheRepository;

    public CommentaireService(CommentaireRepository commentaireRepository, UtilisateurRepository utilisateurRepository, TacheRepository tacheRepository) {
        this.commentaireRepository = commentaireRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.tacheRepository = tacheRepository;
    }

    public void ajouterCommentaire(String texte, Long utilisateurId, Long tacheId) {
        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurId)
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur non trouvé"));
        Tache tache = tacheRepository.findById(tacheId)
                .orElseThrow(() -> new IllegalArgumentException("Tâche non trouvée"));
        Commentaire commentaire = new Commentaire(texte, utilisateur, tache);
        commentaireRepository.save(commentaire);
    }

}
