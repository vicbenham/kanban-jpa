package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.TriTaches;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class ChargementTachesTest {

    private static final int NOMBRE_TACHES = 6;

    @Autowired
    private TestEntityManager em;

    @Autowired
    private EntityManagerFactory emf;

    @Autowired
    private TacheRepository taches;

    private Statistics statistiques;

    @BeforeEach
    void creerDonnees() {
        Projet projet = em.persist(new Projet("Site web"));
        for (int i = 1; i <= NOMBRE_TACHES; i++) {
            Utilisateur u = em.persist(new Utilisateur("Personne " + i, "personne" + i + "@kanban.fr"));
            Tache t = new Tache("Tâche " + i, null, Priorite.MOYENNE, null);
            t.ajouterEtiquette("lot-" + i);
            t.assigner(u);
            t.setProjet(projet);
            em.persist(t);
        }
        em.flush();
        em.clear();
        statistiques = emf.unwrap(SessionFactory.class).getStatistics();
        statistiques.clear();
    }

    @Test
    void findAllChargeLesTachesEtLeursRelationsEnUneRequete() {
        verifierUneSeuleRequete(() -> taches.findAll());
    }

    @Test
    void findAllTrieChargeLesTachesEtLeursRelationsEnUneRequete() {
        verifierUneSeuleRequete(() -> taches.findAll(TriTaches.TITRE.getSort()));
    }

    @Test
    void unePageNeDeclenchePasUneRequeteParTache() {
        List<Tache> page = taches.findAll(PageRequest.of(0, 4, TriTaches.TITRE.getSort())).getContent();
        parcourir(page);

        assertThat(page).hasSize(4);
        assertThat(statistiques.getPrepareStatementCount()).isLessThanOrEqualTo(3);
    }

    private void verifierUneSeuleRequete(Supplier<List<Tache>> chargement) {
        List<Tache> liste = chargement.get();
        parcourir(liste);

        assertThat(liste).hasSize(NOMBRE_TACHES);
        assertThat(statistiques.getPrepareStatementCount()).isEqualTo(1);
    }

    private static void parcourir(List<Tache> liste) {
        liste.forEach(t -> System.out.println(t + " " + t.getAssigne().getNom() + " "
                + t.getProjet().getNom() + " " + t.getEtiquettes()));
    }
}
