package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.repository.ChargeUtilisateur;
import fr.codingfactory.kanban.repository.NombreParStatut;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Statistiques calculées par la base (US-9) : group by / count en JPQL,
 * résultats projetés dans des records. Remplace la version du jour 1 en streams,
 * qui chargeait toutes les tâches en mémoire.
 */
@Service
public class StatistiquesService {

    private final TacheRepository taches;

    public StatistiquesService(TacheRepository taches) {
        this.taches = taches;
    }

    /** Tous les statuts, dans l'ordre de l'enum, y compris ceux à 0. */
    public Map<Statut, Long> nombreParStatut() {
        Map<Statut, Long> resultat = new EnumMap<>(Statut.class);
        Arrays.stream(Statut.values()).forEach(s -> resultat.put(s, 0L));
        taches.compterParStatut().forEach(n -> resultat.put(n.statut(), n.nombre()));
        return resultat;
    }

    /** Pourcentage de tâches terminées, 0 s'il n'y a aucune tâche. */
    public double tauxAvancement() {
        Map<Statut, Long> parStatut = nombreParStatut();
        long total = parStatut.values().stream().mapToLong(Long::longValue).sum();
        return total == 0 ? 0 : parStatut.get(Statut.TERMINEE) * 100.0 / total;
    }

    /** Tâches non terminées par personne, de la plus chargée à la moins chargée. */
    public List<ChargeUtilisateur> chargeParUtilisateur() {
        return taches.chargeParUtilisateur(Statut.TERMINEE);
    }

    public List<Tache> enRetard() {
        return enRetard(LocalDate.now());
    }

    /** Variante qui fixe la date du jour (utile pour la démo et les tests). */
    public List<Tache> enRetard(LocalDate aujourdhui) {
        return taches.enRetard(aujourdhui, Statut.TERMINEE);
    }
}
