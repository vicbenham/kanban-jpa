package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.exception.TransitionInvalideException;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;


@Entity
public class Tache implements Comparable<Tache> {

    private static final Comparator<Tache> ORDRE_NATUREL =
            Comparator.comparing(Tache::getPriorite).reversed()
                    .thenComparing(Tache::getEcheance,
                                   Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Tache::getId,
                                   Comparator.nullsLast(Comparator.naturalOrder()));

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String titre;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.A_FAIRE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priorite priorite;

    private LocalDate echeance;          // peut être null

    @ManyToOne
    @JoinColumn(name = "assigne_id")
    private Utilisateur assigne;         // peut être null

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tache_etiquettes", joinColumns = @JoinColumn(name = "tache_id"))
    @Column(name = "etiquette")
    private Set<String> etiquettes = new HashSet<>();

    @ManyToOne
    @JoinColumn(name = "projet_id")
    private Projet projet;
    @OneToMany(mappedBy = "tache", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<Commentaire> commentaires = new HashSet<>();

    protected Tache() {
    }

    public Tache(String titre, Priorite priorite) {
        this(titre, "", priorite, null);
    }

    public Tache(String titre, String description,
                 Priorite priorite, LocalDate echeance) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        if (priorite == null) {
            throw new IllegalArgumentException("La priorité est obligatoire");
        }
        this.titre = titre;
        this.description = description;
        this.priorite = priorite;
        this.echeance = echeance;
    }

    // ---------- Méthodes métier ----------

    public void assigner(Utilisateur utilisateur) {
        this.assigne = utilisateur;
    }

    /**
     * Change le statut en respectant deux règles :
     * une tâche terminée ne revient pas « à faire »,
     * une tâche « à faire » ne peut pas être terminée directement.
     * Une violation lève TransitionInvalideException (-> 409 dans l'API).
     */
    public void changerStatut(Statut nouveau) {
        if (nouveau == null) {
            throw new IllegalArgumentException("Le statut est obligatoire");
        }
        if (statut == Statut.TERMINEE && nouveau == Statut.A_FAIRE) {
            throw new TransitionInvalideException(statut, nouveau);
        }
        if (statut == Statut.A_FAIRE && nouveau == Statut.TERMINEE) {
            throw new TransitionInvalideException(statut, nouveau);
        }
        this.statut = nouveau;
    }

    public void ajouterEtiquette(String etiquette) {
        if (etiquette == null || etiquette.isBlank()) {
            throw new IllegalArgumentException("Étiquette vide");
        }
        etiquettes.add(etiquette.trim().toLowerCase());
    }

    /** En retard : échéance dépassée et tâche non terminée. */
    public boolean estEnRetard() {
        return estEnRetard(LocalDate.now());
    }

    /** Variante qui facilite les tests : on fixe la date du jour. */
    public boolean estEnRetard(LocalDate aujourdhui) {
        return echeance != null
                && echeance.isBefore(aujourdhui)
                && statut != Statut.TERMINEE;
    }

    public boolean estTerminee() {
        return statut == Statut.TERMINEE;
    }

    // ---------- Getters / setters ----------

    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public Statut getStatut() { return statut; }
    public Priorite getPriorite() { return priorite; }
    public LocalDate getEcheance() { return echeance; }
    public Utilisateur getAssigne() { return assigne; }

    /** Copie triée et non modifiable : on ne peut pas contourner ajouterEtiquette. */
    public Set<String> getEtiquettes() {
        return Collections.unmodifiableSortedSet(new TreeSet<>(etiquettes));
    }

    public Projet getProjet() { return projet; }

    public void setTitre(String titre) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        this.titre = titre;
    }

    public void setProjet(Projet projet) {
        this.projet = projet;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setPriorite(Priorite priorite) {
        if (priorite == null) {
            throw new IllegalArgumentException("La priorité est obligatoire");
        }
        this.priorite = priorite;
    }

    public void setEcheance(LocalDate echeance) {
        this.echeance = echeance;
    }

    // ---------- equals / hashCode / compareTo / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tache autre)) return false;
        return id != null && id.equals(autre.id);
    }

    /** Constant : ne change pas quand la base attribue l'id. */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public int compareTo(Tache autre) {
        return ORDRE_NATUREL.compare(this, autre);
    }

    @Override
    public String toString() {
        return "#" + id + " [" + priorite + "] " + titre + " (" + statut + ")";
    }
}
