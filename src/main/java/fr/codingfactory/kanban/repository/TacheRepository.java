package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface TacheRepository extends JpaRepository<Tache, Long> {

    @Override
    @EntityGraph(attributePaths = {"assigne", "projet", "etiquettes"})
    List<Tache> findAll();

    @Override
    @EntityGraph(attributePaths = {"assigne", "projet", "etiquettes"})
    List<Tache> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = {"assigne", "projet"})
    Page<Tache> findAll(Pageable pageable);

    List<Tache> findByStatut(Statut statut);
    List<Tache> findByAssigneId(Long utilisateurId);

    long countByAssigneIdAndStatut(Long utilisateurId, Statut statut);

    @Query("""
            select distinct t from Tache t
            left join t.assigne a
            left join t.etiquettes e
            where (:statut is null or t.statut = :statut)
              and (:priorite is null or t.priorite = :priorite)
              and (:assigneId is null or a.id = :assigneId)
              and (:mot is null or lower(t.titre) like lower(concat('%', :mot, '%')))
              and (:etiquette is null or lower(e) = lower(:etiquette))
            """)
    List<Tache> rechercher(@Param("statut") Statut statut,
                           @Param("priorite") Priorite priorite,
                           @Param("assigneId") Long assigneId,
                           @Param("mot") String mot,
                           @Param("etiquette") String etiquette);

    List<Tache> findByProjetId(Long projetId);

    // ---------- Statistiques calculées par la base (US-9) ----------

    @Query("""
            select new fr.codingfactory.kanban.repository.NombreParStatut(t.statut, count(t))
            from Tache t
            group by t.statut
            """)
    List<NombreParStatut> compterParStatut();

    /**
     * Tâches non terminées par personne. On part de Utilisateur avec un left join
     * pour garder aussi les personnes sans aucune tâche (charge 0).
     */
    @Query("""
            select new fr.codingfactory.kanban.repository.ChargeUtilisateur(u.nom, count(t))
            from Utilisateur u
            left join Tache t on t.assigne = u and t.statut <> :terminee
            group by u.id, u.nom
            order by count(t) desc, u.nom
            """)
    List<ChargeUtilisateur> chargeParUtilisateur(@Param("terminee") Statut terminee);

    /** Échéance dépassée et tâche non terminée ; les tâches sans échéance sont exclues. */
    @Query("""
            select t from Tache t
            where t.echeance < :aujourdhui
              and t.statut <> :terminee
            order by t.echeance
            """)
    List<Tache> enRetard(@Param("aujourdhui") LocalDate aujourdhui,
                         @Param("terminee") Statut terminee);
}
