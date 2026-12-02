package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.EmailDejaUtiliseException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurs;

    public UtilisateurService(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    public List<Utilisateur> lister() {
        return utilisateurs.findAll();
    }

    public Utilisateur creer(String nom, String email) {
        if (utilisateurs.existsByEmailIgnoreCase(email)) {
            throw new EmailDejaUtiliseException(email);
        }
        return utilisateurs.save(new Utilisateur(nom, email));   // la base attribue l'id
    }

    public Utilisateur trouver(Long id) {
        return utilisateurs.findById(id).orElseThrow(() -> new UtilisateurIntrouvableException(id));
    }

    public long compter() {
        return utilisateurs.count();
    }
}
