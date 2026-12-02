package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.ProjetService;
import fr.codingfactory.kanban.service.CommentaireService;
import fr.codingfactory.kanban.service.Statistiques;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.UtilisateurService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Set;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage.
 * C'est le "main" de notre application console.
 */
@Component
public class DemoKanban implements CommandLineRunner {

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;
    private final ProjetService projetService;
    private final CommentaireService commentaireService;

    public DemoKanban(TacheService tacheService, UtilisateurService utilisateurService,
                      ProjetService projetService, CommentaireService commentaireService) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
        this.projetService = projetService;
        this.commentaireService = commentaireService;
    }

    @Override
    public void run(String... args) {
        System.out.println();
        System.out.println("=== Au démarrage : " + tacheService.compter() + " tâche(s) enregistrée(s) ===");

        if (utilisateurService.compter() == 0) {
            creerDonneesDeDemo();
        }

        testerPersistanceDuStatut();

        System.out.println("\n--- Toutes les tâches ---");
        tacheService.lister().forEach(System.out::println);

        System.out.println("\n--- Tâches EN_COURS ---");
        tacheService.parStatut(Statut.EN_COURS).forEach(System.out::println);

        System.out.println("\n--- Tâches d'Alice ---");
        utilisateurService.lister().stream()
                .filter(utilisateur -> utilisateur.getNom().equalsIgnoreCase("Alice"))
                .findFirst()
                .ifPresent(alice -> tacheService.assigneesA(alice.getId()).forEach(System.out::println));

        System.out.println("\n--- Recherche : tâche priorité CRITIQUE contenant « créer » avec l'étiquette back assignée à Bob ---");
        utilisateurService.lister().stream()
                .filter(utilisateur -> utilisateur.getNom().equalsIgnoreCase("Bob"))
                .findFirst()
                .ifPresent(bob -> tacheService.rechercher(
                        null, Priorite.CRITIQUE, bob.getId(), "créer", "back"
                ).forEach(System.out::println));

        System.out.println("\n--- Recherche par titre et étiquette ---");
        tacheService.rechercher(null, null, null, "README", "DOC").forEach(System.out::println);

        System.out.println("\n--- Une transition interdite ---");
        Tache derniere = tacheService.lister().get(tacheService.lister().size() - 1);
        try {
            tacheService.changerStatut(derniere.getId(), Statut.TERMINEE);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        demontrerModification();

        afficherProjets();

        System.out.println("\n--- Statistiques ---");
        Statistiques stats = tacheService.statistiques();
        System.out.println("Par statut      : " + stats.nombreParStatutComplet());
        System.out.println("Avancement      : " + Math.round(stats.tauxAvancement()) + " %");
        System.out.println(stats.resumeParUtilisateur());
        System.out.println();
    }

    private void creerDonneesDeDemo() {
        System.out.println("Base vide : création des données de démonstration");
        Utilisateur alice = utilisateurService.creer("Alice", "alice@kanban.fr");
        Utilisateur bob = utilisateurService.creer("Bob", "bob@kanban.fr");

        LocalDate j = LocalDate.now();
        Tache t1 = tacheService.creer("Maquetter l'écran d'accueil", "Figma",
                Priorite.HAUTE, j.plusDays(2), "ux");
        Tache t2 = tacheService.creer("Créer la base de données", null,
                Priorite.CRITIQUE, j.plusDays(1), "back", "jpa");
        tacheService.creer("Écrire le README", null, Priorite.BASSE, null, "doc");

        tacheService.assigner(t1.getId(), alice.getId());
        tacheService.assigner(t2.getId(), bob.getId());
        tacheService.changerStatut(t2.getId(), Statut.EN_COURS);
    }


    private void testerPersistanceDuStatut() {
        System.out.println("[ Test de persistance du statut ]");
        tacheService.lister().stream()
                .filter(t -> t.getTitre().equals(TITRE_TEST_PERSISTANCE))
                .findFirst()
                .ifPresentOrElse(t -> {
                    if (t.getStatut() == Statut.A_FAIRE) {
                        tacheService.changerStatut(t.getId(), Statut.EN_COURS);
                        System.out.println("#" + t.getId() + " passe EN_COURS : relancez pour vérifier.");
                    } else {
                        System.out.println("#" + t.getId() + " relue depuis la base : " + t.getStatut()
                                + (t.getStatut() == Statut.EN_COURS ? " -> statut conservé" : ""));
                    }
                }, () -> System.out.println("Tâche « " + TITRE_TEST_PERSISTANCE + " » introuvable"));
    }

    /**
     * Projets (US-5) : le projet de démo est créé une seule fois, puis relu
     * aux lancements suivants. Les tâches sont lues par findByProjetId.
     */
    private void afficherProjets() {
        System.out.println("\n--- Projets ---");
        if (projetService.lister().isEmpty()) {
            Projet site = projetService.creer("Site web");
            tacheService.lister().stream()
                    .filter(t -> TITRES_PROJET_DEMO.contains(t.getTitre()))
                    .forEach(t -> projetService.ajouterTache(site.getId(), t.getId()));
        }
        for (Projet p : projetService.lister()) {
            System.out.println(p);
            projetService.taches(p.getId()).forEach(t -> System.out.println("  " + t));
        }
    }


    private void demontrerModification() {
        System.out.println("\n--- Modifier une tâche ---");
        tacheService.lister().stream()
                .filter(t -> t.getTitre().equals(TITRE_TACHE_MODIFIEE))
                .findFirst()
                .ifPresentOrElse(t -> {
                    System.out.println("Avant : " + detail(t));
                    Tache modifiee = tacheService.modifier(t.getId(), null,
                            "Lancement, console H2, schéma des tables", null,
                            LocalDate.now().plusDays(5));
                    System.out.println("Après : " + detail(modifiee));

                    try {
                        tacheService.modifier(t.getId(), " ", null, null, null);
                    } catch (IllegalArgumentException e) {
                        System.out.println("Refusé : " + e.getMessage());
                    }
                }, () -> System.out.println("Tâche « " + TITRE_TACHE_MODIFIEE + " » introuvable"));

        try {
            tacheService.modifier(999L, "Titre", "Description", Priorite.BASSE, LocalDate.now());
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }
    }

    private static String detail(Tache t) {
        return t + " | description : " + t.getDescription() + " | échéance : " + t.getEcheance();
    }

    private static final String TITRE_TACHE_MODIFIEE = "Écrire le README";

    private static final Set<String> TITRES_PROJET_DEMO =
            Set.of("Maquetter l'écran d'accueil", "Écrire le README");

    private static final String TITRE_TEST_PERSISTANCE = "Maquetter l'écran d'accueil";
}