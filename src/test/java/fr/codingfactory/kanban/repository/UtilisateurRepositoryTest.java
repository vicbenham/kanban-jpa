package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Utilisateur;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class UtilisateurRepositoryTest {

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Test
    void existsByEmailIgnoreCaseIgnoreLaCasse() {
        utilisateurs.save(new Utilisateur("Alice", "alice@kanban.fr"));

        assertThat(utilisateurs.existsByEmailIgnoreCase("ALICE@Kanban.fr")).isTrue();
        assertThat(utilisateurs.existsByEmailIgnoreCase("bob@kanban.fr")).isFalse();
    }

    @Test
    void laBaseRefuseUnEmailEnDouble() {
        utilisateurs.saveAndFlush(new Utilisateur("Alice", "alice@kanban.fr"));

        assertThatThrownBy(() -> utilisateurs.saveAndFlush(new Utilisateur("Alice bis", "alice@kanban.fr")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
