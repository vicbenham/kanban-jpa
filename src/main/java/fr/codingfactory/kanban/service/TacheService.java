package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.LimiteWipDepasseeException;
import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.ChangementStatut;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.ChangementStatutRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;


@Service
public class TacheService {

    private final TacheRepository taches;
    private final UtilisateurService utilisateurs;
    private final ChangementStatutRepository changementsStatut;
    private final int limiteWip;

    public TacheService(TacheRepository taches, UtilisateurService utilisateurs,
                        ChangementStatutRepository changementsStatut,
                        @Value("${kanban.wip-max}") int limiteWip) {
        this.taches = taches;
        this.utilisateurs = utilisateurs;
        this.changementsStatut = changementsStatut;
        this.limiteWip = limiteWip;
    }

    public List<Tache> lister() {
        return taches.findAll().stream().sorted().toList();
    }

    public List<Tache> lister(TriTaches tri) {
        return taches.findAll(tri.getSort());
    }

    public Page<Tache> page(int numero, int taille, TriTaches tri) {
        return taches.findAll(PageRequest.of(numero, taille, tri.getSort()));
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

    @Transactional
    public Tache changerStatut(Long id, Statut nouveau) {
        Tache t = trouver(id);
        Statut ancien = t.getStatut();
        if (nouveau == Statut.EN_COURS && ancien != Statut.EN_COURS && t.getAssigne() != null) {
            verifierLimiteWip(t.getAssigne());
        }
        t.changerStatut(nouveau);
        Tache sauvegardee = taches.save(t);
        changementsStatut.save(new ChangementStatut(sauvegardee, ancien, nouveau));
        return sauvegardee;
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurs.trouver(utilisateurId);
        if (t.getStatut() == Statut.EN_COURS && !u.equals(t.getAssigne())) {
            verifierLimiteWip(u);
        }
        t.assigner(u);
        return taches.save(t);
    }

    private void verifierLimiteWip(Utilisateur u) {
        if (taches.countByAssigneIdAndStatut(u.getId(), Statut.EN_COURS) >= limiteWip) {
            throw new LimiteWipDepasseeException(u.getNom(), limiteWip);
        }
    }

    @Transactional
    public void supprimer(Long id) {
        if (!taches.existsById(id)) {
            throw new TacheIntrouvableException(id);
        }
        changementsStatut.deleteByTacheId(id);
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

    public List<ChangementStatut> historique(Long tacheId) {
        trouver(tacheId);
        return changementsStatut.findByTacheIdOrderByDateAsc(tacheId);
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
}
