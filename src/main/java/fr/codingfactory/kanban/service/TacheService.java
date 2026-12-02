package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;


@Service
public class TacheService {

    private final TacheRepository taches;
    private final UtilisateurService utilisateurs;

    public TacheService(TacheRepository taches, UtilisateurService utilisateurs) {
        this.taches = taches;
        this.utilisateurs = utilisateurs;
    }

    public List<Tache> lister() {
        return taches.findAll().stream().sorted().toList();
    }

    public List<Tache> parStatut(Statut statut) {
        return taches.findByStatut(statut).stream().sorted().toList();
    }

    public Tache trouver(Long id) {
        return taches.findById(id).orElseThrow(() -> new TacheIntrouvableException(id));
    }

    public Tache creer(String titre, String description, Priorite priorite, LocalDate echeance,
                       String... etiquettes) {
        Tache t = new Tache(titre, description, priorite, echeance);
        for (String e : etiquettes) {
            t.ajouterEtiquette(e);
        }
        return taches.save(t);
    }

    public Tache changerStatut(Long id, Statut nouveau) {
        Tache t = trouver(id);
        t.changerStatut(nouveau);
        return taches.save(t);
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurs.trouver(utilisateurId);
        t.assigner(u);
        return taches.save(t);
    }

    public void supprimer(Long id) {
        if (!taches.existsById(id)) {
            throw new TacheIntrouvableException(id);
        }
        taches.deleteById(id);
    }

    public Tache modifier(Long id, String titre, String description, Priorite priorite, LocalDate echeance) {
        Tache t = trouver(id);
        if (titre != null) t.setTitre(titre);
        if (description != null) t.setDescription(description);
        if (priorite != null) t.setPriorite(priorite);
        if (echeance != null) t.setEcheance(echeance);
        return taches.save(t);
    }

    public List<Tache> assigneesA(Long utilisateurId) {
        utilisateurs.trouver(utilisateurId);
        return taches.findByAssigneId(utilisateurId).stream().sorted().toList();
    }

    public List<Tache> rechercher(Statut statut, Priorite priorite, Long assigneId,
                                  String mot, String etiquette) {
        String motNormalise = normaliser(mot);
        String etiquetteNormalisee = normaliser(etiquette);
        if (etiquetteNormalisee != null) {
            etiquetteNormalisee = etiquetteNormalisee.toLowerCase(Locale.ROOT);
        }
        return taches.rechercher(statut, priorite, assigneId, motNormalise, etiquetteNormalisee)
                .stream().sorted().toList();
    }

    private String normaliser(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        return valeur.trim();
    }

    public long compter() {
        return taches.count();
    }

    public Statistiques statistiques() {
        return new Statistiques(taches.findAll());
    }
}
