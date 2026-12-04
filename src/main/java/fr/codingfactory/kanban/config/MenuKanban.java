package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.service.StatistiquesService;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.UtilisateurService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Menu console (US-7) : piloter le Kanban au clavier.
 * Actif seulement avec kanban.mode=menu (sinon c'est DemoKanban qui s'exécute).
 * Le menu ne contient aucune règle métier : il lit la saisie, appelle les
 * services et affiche le résultat ou le message d'erreur.
 */
@Component
@ConditionalOnProperty(name = "kanban.mode", havingValue = "menu")
public class MenuKanban implements CommandLineRunner {

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;
    private final StatistiquesService statistiquesService;
    private final ConfigurableApplicationContext contexte;
    private Scanner clavier;

    public MenuKanban(TacheService tacheService, UtilisateurService utilisateurService,
                      StatistiquesService statistiquesService, ConfigurableApplicationContext contexte) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
        this.statistiquesService = statistiquesService;
        this.contexte = contexte;
    }

    @Override
    public void run(String... args) {
        clavier = new Scanner(System.in);
        boolean continuer = true;
        while (continuer) {
            afficherMenu();
            try {
                continuer = executer(lire("Votre choix"));
            } catch (KanbanException | IllegalArgumentException e) {
                System.out.println("Erreur : " + e.getMessage());
            } catch (NoSuchElementException e) {
                continuer = false;
            }
        }
        System.out.println("Au revoir.");
        System.exit(SpringApplication.exit(contexte));
    }

    private void afficherMenu() {
        System.out.println("""

                ===== Kanban =====
                1. Lister les tâches
                2. Créer une tâche
                3. Faire avancer une tâche
                4. Assigner une tâche
                5. Rechercher des tâches
                6. Statistiques
                0. Quitter""");
    }

    /** @return false pour quitter */
    private boolean executer(String choix) {
        switch (choix) {
            case "1" -> lister();
            case "2" -> creer();
            case "3" -> faireAvancer();
            case "4" -> assigner();
            case "5" -> rechercher();
            case "6" -> afficherStatistiques();
            case "0" -> {
                return false;
            }
            default -> System.out.println("Choix inconnu : " + choix);
        }
        return true;
    }

    // ---------- Actions ----------

    private void lister() {
        afficher(tacheService.lister());
    }

    private void creer() {
        String titre = lire("Titre");
        String description = lireFacultatif("Description");
        Priorite priorite = lireEnum("Priorité", Priorite.class);
        LocalDate echeance = lireDate("Échéance (AAAA-MM-JJ)");
        String[] etiquettes = lireListe("Étiquettes (séparées par des virgules)");
        Tache t = tacheService.creer(titre, description, priorite, echeance, etiquettes);
        System.out.println("Créée : " + t);
    }

    private void faireAvancer() {
        Long id = lireId("Id de la tâche");
        Statut statut = lireEnum("Nouveau statut", Statut.class);
        System.out.println("Mise à jour : " + tacheService.changerStatut(id, statut));
    }

    private void assigner() {
        utilisateurService.lister().forEach(u -> System.out.println("  #" + u.getId() + " " + u.getNom()));
        Long tacheId = lireId("Id de la tâche");
        Long utilisateurId = lireId("Id de l'utilisateur");
        System.out.println("Assignée : " + tacheService.assigner(tacheId, utilisateurId));
    }

    private void rechercher() {
        System.out.println("(laisser vide pour ignorer un critère)");
        Statut statut = lireEnumFacultatif("Statut", Statut.class);
        Priorite priorite = lireEnumFacultatif("Priorité", Priorite.class);
        String assigne = lireFacultatif("Id de la personne assignée");
        Long assigneId = assigne == null ? null : enNombre(assigne);
        String mot = lireFacultatif("Mot du titre");
        String etiquette = lireFacultatif("Étiquette");
        afficher(tacheService.rechercher(statut, priorite, assigneId, mot, etiquette));
    }

    private void afficherStatistiques() {
        System.out.println("Par statut : " + statistiquesService.nombreParStatut());
        System.out.println("Avancement : " + Math.round(statistiquesService.tauxAvancement()) + " %");
        System.out.println("Charge par personne (tâches non terminées) :");
        statistiquesService.chargeParUtilisateur().forEach(c ->
                System.out.println("  " + c.nom() + " : " + c.nombreTaches()));

        LocalDate date = lireDate("Tâches en retard au (AAAA-MM-JJ, vide = aujourd'hui)");
        LocalDate reference = date == null ? LocalDate.now() : date;
        List<Tache> enRetard = statistiquesService.enRetard(reference);
        System.out.println("En retard au " + reference + " : " + enRetard.size() + " tâche(s)");
        enRetard.forEach(t -> System.out.println("  " + t + " échéance " + t.getEcheance()));
    }

    private static void afficher(List<Tache> taches) {
        if (taches.isEmpty()) {
            System.out.println("Aucune tâche.");
        }
        taches.forEach(t -> System.out.println("  " + t));
    }

    // ---------- Lecture de la saisie ----------

    private String lire(String invite) {
        System.out.print(invite + " : ");
        return clavier.nextLine().trim();
    }

    private String lireFacultatif(String invite) {
        String saisie = lire(invite);
        return saisie.isEmpty() ? null : saisie;
    }

    private Long lireId(String invite) {
        return enNombre(lire(invite));
    }

    private static Long enNombre(String saisie) {
        try {
            return Long.valueOf(saisie);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Nombre attendu : " + saisie);
        }
    }

    private LocalDate lireDate(String invite) {
        String saisie = lireFacultatif(invite);
        if (saisie == null) {
            return null;
        }
        try {
            return LocalDate.parse(saisie);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Date invalide (format AAAA-MM-JJ) : " + saisie);
        }
    }

    private String[] lireListe(String invite) {
        String saisie = lireFacultatif(invite);
        return saisie == null ? new String[0] : saisie.split("\\s*,\\s*");
    }

    private <E extends Enum<E>> E lireEnum(String invite, Class<E> type) {
        E valeur = lireEnumFacultatif(invite, type);
        if (valeur == null) {
            throw new IllegalArgumentException(invite + " obligatoire");
        }
        return valeur;
    }
    
    private <E extends Enum<E>> E lireEnumFacultatif(String invite, Class<E> type) {
        String saisie = lireFacultatif(invite + " " + Arrays.toString(type.getEnumConstants()));
        if (saisie == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, saisie.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Valeur inconnue : " + saisie);
        }
    }
}
