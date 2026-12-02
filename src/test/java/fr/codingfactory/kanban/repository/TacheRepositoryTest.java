package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.TriTaches;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TacheRepositoryTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 2);

    @Autowired
    private TestEntityManager em;

    @Autowired
    private TacheRepository taches;

    private Utilisateur alice;
    private Utilisateur bob;
    private Tache maquette;
    private Tache base;
    private Tache readme;

    @BeforeEach
    void creerDonnees() {
        alice = em.persist(new Utilisateur("Alice", "alice@kanban.fr"));
        bob = em.persist(new Utilisateur("Bob", "bob@kanban.fr"));
        em.persist(new Utilisateur("Carole", "carole@kanban.fr"));

        maquette = new Tache("Maquetter l'écran d'accueil", "Figma", Priorite.HAUTE, AUJOURDHUI.minusDays(3));
        maquette.ajouterEtiquette("ux");
        maquette.assigner(alice);
        em.persist(maquette);

        base = new Tache("Créer la base de données", null, Priorite.CRITIQUE, AUJOURDHUI.plusDays(1));
        base.ajouterEtiquette("back");
        base.ajouterEtiquette("jpa");
        base.assigner(bob);
        base.changerStatut(Statut.EN_COURS);
        em.persist(base);

        readme = new Tache("Écrire le README", null, Priorite.BASSE, null);
        readme.ajouterEtiquette("doc");
        em.persist(readme);

        em.flush();
        em.clear();
    }

    @Test
    void rechercherSansCritereRenvoieToutesLesTaches() {
        assertThat(titres(taches.rechercher(null, null, null, null, null)))
                .containsExactlyInAnyOrder(maquette.getTitre(), base.getTitre(), readme.getTitre());
    }

    @Test
    void rechercherGardeLesTachesNonAssignees() {
        assertThat(titres(taches.rechercher(Statut.A_FAIRE, null, null, null, null)))
                .containsExactlyInAnyOrder(maquette.getTitre(), readme.getTitre());
    }

    @Test
    void rechercherParMotEstInsensibleALaCasse() {
        assertThat(titres(taches.rechercher(null, null, null, "BASE", null)))
                .containsExactly(base.getTitre());
    }

    @Test
    void rechercherParEtiquetteEstInsensibleALaCasse() {
        assertThat(titres(taches.rechercher(null, null, null, null, "UX")))
                .containsExactly(maquette.getTitre());
    }

    @Test
    void rechercherNeDupliquePasUneTacheAPlusieursEtiquettes() {
        assertThat(taches.rechercher(null, Priorite.CRITIQUE, null, null, null)).hasSize(1);
    }

    @Test
    void rechercherCombineLesCriteres() {
        assertThat(titres(taches.rechercher(Statut.EN_COURS, Priorite.CRITIQUE, bob.getId(), "créer", "jpa")))
                .containsExactly(base.getTitre());
        assertThat(taches.rechercher(Statut.EN_COURS, Priorite.CRITIQUE, alice.getId(), null, null)).isEmpty();
    }

    @Test
    void findByStatutRenvoieLesTachesDuStatut() {
        assertThat(titres(taches.findByStatut(Statut.EN_COURS))).containsExactly(base.getTitre());
    }

    @Test
    void findByAssigneIdRenvoieLesTachesDeLaPersonne() {
        assertThat(titres(taches.findByAssigneId(alice.getId()))).containsExactly(maquette.getTitre());
    }

    @Test
    void countByAssigneIdAndStatutCompteLesTachesEnCoursDeLaPersonne() {
        assertThat(taches.countByAssigneIdAndStatut(bob.getId(), Statut.EN_COURS)).isEqualTo(1);
        assertThat(taches.countByAssigneIdAndStatut(alice.getId(), Statut.EN_COURS)).isZero();
    }

    @Test
    void trierParEcheanceMetLesTachesSansEcheanceALaFin() {
        assertThat(titres(taches.findAll(TriTaches.ECHEANCE.getSort())))
                .containsExactly(maquette.getTitre(), base.getTitre(), readme.getTitre());
    }

    @Test
    void paginerDecoupeLaListeTriee() {
        Page<Tache> premiere = taches.findAll(PageRequest.of(0, 2, TriTaches.TITRE.getSort()));
        Page<Tache> seconde = taches.findAll(PageRequest.of(1, 2, TriTaches.TITRE.getSort()));

        assertThat(premiere.getTotalElements()).isEqualTo(3);
        assertThat(premiere.getTotalPages()).isEqualTo(2);
        assertThat(titres(premiere.getContent())).containsExactly(base.getTitre(), maquette.getTitre());
        assertThat(titres(seconde.getContent())).containsExactly(readme.getTitre());
    }

    @Test
    void compterParStatutGroupeParStatut() {
        assertThat(taches.compterParStatut()).containsExactlyInAnyOrder(
                new NombreParStatut(Statut.A_FAIRE, 2L),
                new NombreParStatut(Statut.EN_COURS, 1L));
    }

    @Test
    void chargeParUtilisateurGardeLesPersonnesSansTache() {
        assertThat(taches.chargeParUtilisateur(Statut.TERMINEE)).containsExactly(
                new ChargeUtilisateur("Alice", 1L),
                new ChargeUtilisateur("Bob", 1L),
                new ChargeUtilisateur("Carole", 0L));
    }

    @Test
    void chargeParUtilisateurIgnoreLesTachesTerminees() {
        Tache terminee = taches.findById(base.getId()).orElseThrow();
        terminee.changerStatut(Statut.TERMINEE);
        taches.saveAndFlush(terminee);

        assertThat(taches.chargeParUtilisateur(Statut.TERMINEE))
                .contains(new ChargeUtilisateur("Bob", 0L));
    }

    @Test
    void enRetardExclutLesTachesSansEcheanceEtTerminees() {
        assertThat(titres(taches.enRetard(AUJOURDHUI, Statut.TERMINEE))).containsExactly(maquette.getTitre());
        assertThat(titres(taches.enRetard(AUJOURDHUI.plusDays(10), Statut.TERMINEE)))
                .containsExactly(maquette.getTitre(), base.getTitre());
    }

    private static List<String> titres(List<Tache> liste) {
        return liste.stream().map(Tache::getTitre).toList();
    }
}
