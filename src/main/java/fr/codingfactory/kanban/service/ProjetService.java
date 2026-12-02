package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.ProjetIntrouvableException;
import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.repository.ChangementStatutRepository;
import fr.codingfactory.kanban.repository.ProjetRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjetService {

    private final ProjetRepository projets;
    private final TacheRepository taches;
    private final ChangementStatutRepository changementsStatut;

    public ProjetService(ProjetRepository projets, TacheRepository taches,
                         ChangementStatutRepository changementsStatut) {
        this.projets = projets;
        this.taches = taches;
        this.changementsStatut = changementsStatut;
    }

    public List<Projet> lister() {
        return projets.findAll();
    }

    public Projet trouver(Long projetId) {
        return projets.findById(projetId).orElseThrow(() -> new ProjetIntrouvableException(projetId));
    }

    public Projet creer(String nom) {
        return projets.save(new Projet(nom));            // la base attribue l'id
    }

    public Tache ajouterTache(Long projetId, Long tacheId) {
        Projet p = trouver(projetId);
        Tache t = taches.findById(tacheId).orElseThrow(() -> new TacheIntrouvableException(tacheId));
        t.setProjet(p);
        return taches.save(t);                           // sans save, l'UPDATE ne part jamais
    }

    /** Par la requête findByProjetId, et pas par la liste LAZY du projet. */
    public List<Tache> taches(Long projetId) {
        trouver(projetId);
        return taches.findByProjetId(projetId).stream().sorted().toList();
    }

    /** Supprime aussi les tâches du projet (cascade + orphanRemoval). */
    @Transactional
    public void supprimer(Long projetId) {
        if (!projets.existsById(projetId)) {
            throw new ProjetIntrouvableException(projetId);
        }
        changementsStatut.deleteByTacheProjetId(projetId);
        projets.deleteById(projetId);
    }
}
