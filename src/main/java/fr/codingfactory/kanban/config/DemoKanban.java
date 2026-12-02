package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.ProjetService;
import fr.codingfactory.kanban.service.CommentaireService;
import fr.codingfactory.kanban.service.StatistiquesService;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.TriTaches;
import fr.codingfactory.kanban.service.UtilisateurService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage.
 * C'est le "main" de notre application console.
 * Mode par défaut : actif si kanban.mode vaut demo ou n'est pas renseigné
 * (avec kanban.mode=menu, c'est MenuKanban qui s'exécute).
 */
@Component
@ConditionalOnProperty(name = "kanban.mode", havingValue = "demo", matchIfMissing = true)
public class DemoKanban implements CommandLineRunner {

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;
    private final ProjetService projetService;
    private final CommentaireService commentaireService;
    private final StatistiquesService statistiquesService;

    public DemoKanban(TacheService tacheService, UtilisateurService utilisateurService,
                      ProjetService projetService, CommentaireService commentaireService,
                      StatistiquesService statistiquesService) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
        this.projetService = projetService;
        this.commentaireService = commentaireService;
        this.statistiquesService = statistiquesService;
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

        preparerDemoHistorique();
        System.out.println("\n--- Une transition interdite ---");
        Tache derniere = tacheService.lister().get(tacheService.lister().size() - 1);
        try {
            tacheService.changerStatut(derniere.getId(), Statut.TERMINEE);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        afficherHistoriques();
        demontrerModification();

        afficherProjets();
        afficherTriEtPagination();

        demontrerUtilisateurs();
        demontrerErreursMetier();
        demontrerLimiteWip();
        demontrerSuppressionProjet();

        afficherStatistiques();
        System.out.println();
    }

    /**
     * US-9 : statistiques calculées par la base (group by / count en JPQL,
     * projection dans des records). Pour le retard, on simule aussi une date
     * future, car les échéances de démo sont dans les prochains jours.
     */
    private void afficherStatistiques() {
        System.out.println("\n--- Statistiques (calculées par la base) ---");
        System.out.println("Par statut : " + statistiquesService.nombreParStatut());
        System.out.println("Avancement : " + Math.round(statistiquesService.tauxAvancement()) + " %");

        System.out.println("Charge par personne (tâches non terminées) :");
        statistiquesService.chargeParUtilisateur().forEach(c ->
                System.out.println("  " + c.nom() + " : " + c.nombreTaches()));

        LocalDate aujourdhui = LocalDate.now();
        LocalDate dansDixJours = aujourdhui.plusDays(10);
        System.out.println("En retard aujourd'hui : " + statistiquesService.enRetard(aujourdhui).size() + " tâche(s)");
        System.out.println("En retard au " + dansDixJours + " :");
        statistiquesService.enRetard(dansDixJours).forEach(t ->
                System.out.println("  " + t + " échéance " + t.getEcheance()));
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

    /** US-3 : lister les utilisateurs, et les refus à la création. */
    private void demontrerUtilisateurs() {
        System.out.println("\n--- Utilisateurs ---");
        utilisateurService.lister().forEach(u ->
                System.out.println("#" + u.getId() + " " + u.getNom() + " <" + u.getEmail() + ">"));

        essayer("Email déjà utilisé (casse différente)",
                () -> utilisateurService.creer("Alice bis", "ALICE@kanban.fr"));
        essayer("Nom vide", () -> utilisateurService.creer(" ", "carole@kanban.fr"));
        essayer("Email invalide", () -> utilisateurService.creer("Carole", "carole.kanban.fr"));
    }

    /** US-2 : une tâche ou un utilisateur inconnu lève une exception métier. */
    private void demontrerErreursMetier() {
        System.out.println("\n--- Tâche ou utilisateur inconnu ---");
        Long uneTache = tacheService.lister().get(0).getId();
        essayer("Tâche inconnue", () -> tacheService.trouver(ID_INCONNU));
        essayer("Supprimer une tâche inconnue", () -> tacheService.supprimer(ID_INCONNU));
        essayer("Assigner à un utilisateur inconnu", () -> tacheService.assigner(uneTache, ID_INCONNU));
    }

    /**
     * US-2 et US-5 : supprimer une tâche, puis supprimer un projet supprime ses
     * tâches. On travaille sur un projet temporaire pour garder les données de démo.
     */
    private void demontrerSuppressionProjet() {
        System.out.println("\n--- Supprimer une tâche, puis un projet et ses tâches ---");
        long avant = tacheService.compter();

        Projet temporaire = projetService.creer("Projet temporaire");
        for (String titre : List.of("Tâche temporaire 1", "Tâche temporaire 2", "Tâche temporaire 3")) {
            Tache t = tacheService.creer(titre, null, Priorite.MOYENNE, null);
            projetService.ajouterTache(temporaire.getId(), t.getId());
        }
        System.out.println(temporaire + " : " + projetService.taches(temporaire.getId()).size() + " tâche(s)");

        Tache premiere = projetService.taches(temporaire.getId()).get(0);
        tacheService.supprimer(premiere.getId());
        System.out.println("Tâche #" + premiere.getId() + " supprimée -> "
                + projetService.taches(temporaire.getId()).size() + " tâche(s) dans le projet");

        projetService.supprimer(temporaire.getId());
        System.out.println(temporaire + " supprimé -> " + tacheService.compter()
                + " tâche(s) en base (" + avant + " avant)");
        essayer("Tâches du projet supprimé", () -> projetService.taches(temporaire.getId()));
    }

    private void afficherTriEtPagination() {
        System.out.println("\n--- Tâches triées par échéance ---");
        tacheService.lister(TriTaches.ECHEANCE).forEach(t ->
                System.out.println(t + " échéance " + t.getEcheance()));

        System.out.println("\n--- Tâches par pages de " + TAILLE_PAGE + ", triées par titre ---");
        Page<Tache> page = tacheService.page(0, TAILLE_PAGE, TriTaches.TITRE);
        while (true) {
            System.out.println("Page " + (page.getNumber() + 1) + "/" + page.getTotalPages()
                    + " (" + page.getTotalElements() + " tâches)");
            page.forEach(t -> System.out.println("  " + t));
            if (!page.hasNext()) {
                break;
            }
            page = tacheService.page(page.getNumber() + 1, TAILLE_PAGE, TriTaches.TITRE);
        }
    }

    private static final int TAILLE_PAGE = 2;

    private void demontrerLimiteWip() {
        System.out.println("\n--- Limite de tâches en cours par personne ---");
        Utilisateur bob = utilisateurService.lister().stream()
                .filter(u -> u.getNom().equals("Bob"))
                .findFirst()
                .orElseThrow();
        System.out.println(bob.getNom() + " : " + tacheService.parStatut(Statut.EN_COURS).stream()
                .filter(t -> bob.equals(t.getAssigne())).count() + " tâche(s) en cours");

        List<Tache> temporaires = new ArrayList<>();
        for (String titre : List.of("Corriger un bug", "Relire une pull request")) {
            Tache t = tacheService.creer(titre, null, Priorite.MOYENNE, null);
            tacheService.assigner(t.getId(), bob.getId());
            temporaires.add(t);
        }
        tacheService.changerStatut(temporaires.get(0).getId(), Statut.EN_COURS);
        System.out.println(temporaires.get(0).getTitre() + " passe EN_COURS");
        essayer(temporaires.get(1).getTitre() + " EN_COURS",
                () -> tacheService.changerStatut(temporaires.get(1).getId(), Statut.EN_COURS));

        temporaires.forEach(t -> tacheService.supprimer(t.getId()));
    }

    /** Exécute une action qui doit être refusée et affiche le message d'erreur. */
    private static void essayer(String cas, Runnable action) {
        try {
            action.run();
            System.out.println(cas + " : accepté (inattendu)");
        } catch (KanbanException | IllegalArgumentException e) {
            System.out.println(cas + " -> refusé : " + e.getMessage());
        }
    }

    private static final Long ID_INCONNU = 999L;

    private static String detail(Tache t) {
        return t + " | description : " + t.getDescription() + " | échéance : " + t.getEcheance();
    }

    private static final String TITRE_TACHE_MODIFIEE = "Écrire le README";

    private void afficherHistoriques() {
        System.out.println("\n--- Historique des changements de statut ---");
        for (Tache tache : tacheService.lister()) {
            System.out.println(tache);
            var historique = tacheService.historique(tache.getId());
            if (historique.isEmpty()) {
                System.out.println("  Aucun changement de statut");
            } else {
                historique.forEach(changement -> System.out.println(
                        "  " + changement.getDate() + " : "
                                + changement.getAncienStatut() + " -> "
                                + changement.getNouveauStatut()
                ));
            }
        }
    }

    private void preparerDemoHistorique() {
        Tache tacheDemo = tacheService.lister().stream()
                .filter(tache -> tache.getTitre().equals(TITRE_HISTORIQUE_DEMO))
                .findFirst()
                .orElseGet(() -> tacheService.creer(
                        TITRE_HISTORIQUE_DEMO, "Tâche dédiée à la démonstration de l'historique",
                        Priorite.BASSE, null
                ));

        if (tacheService.historique(tacheDemo.getId()).isEmpty()) {
            Statut prochainStatut = tacheDemo.getStatut() == Statut.EN_COURS
                    ? Statut.EN_REVUE
                    : Statut.EN_COURS;
            tacheService.changerStatut(tacheDemo.getId(), prochainStatut);
        }
    }

    private static final Set<String> TITRES_PROJET_DEMO =
            Set.of("Maquetter l'écran d'accueil", "Écrire le README");

    private static final String TITRE_HISTORIQUE_DEMO = "Démonstration de l'historique";
    private static final String TITRE_TEST_PERSISTANCE = "Maquetter l'écran d'accueil";
}