package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Tache;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ProjetRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ProjetRepository projets;

    @Autowired
    private TacheRepository taches;

    @Test
    void findByProjetIdRenvoieLesTachesDuProjet() {
        Projet site = em.persist(new Projet("Site web"));
        Tache maquette = new Tache("Maquetter l'écran d'accueil", null, Priorite.HAUTE, null);
        maquette.setProjet(site);
        em.persist(maquette);
        em.persist(new Tache("Hors projet", null, Priorite.BASSE, null));
        em.flush();

        assertThat(taches.findByProjetId(site.getId()))
                .extracting(Tache::getTitre)
                .containsExactly("Maquetter l'écran d'accueil");
    }

    @Test
    void supprimerUnProjetSupprimeSesTaches() {
        Projet site = em.persist(new Projet("Site web"));
        for (String titre : new String[]{"Tâche 1", "Tâche 2"}) {
            Tache t = new Tache(titre, null, Priorite.MOYENNE, null);
            t.ajouterEtiquette("site");
            t.setProjet(site);
            em.persist(t);
        }
        em.persist(new Tache("Hors projet", null, Priorite.BASSE, null));
        em.flush();
        em.clear();

        projets.deleteById(site.getId());
        em.flush();

        assertThat(projets.count()).isZero();
        assertThat(taches.findAll()).extracting(Tache::getTitre).containsExactly("Hors projet");
    }
}
