package fr.codingfactory.kanban.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Projet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    /**
     * Sert uniquement à la cascade : supprimer le projet supprime ses tâches.
     * Pas de getter : la liste est LAZY, on lit les tâches d'un projet
     * avec TacheRepository.findByProjetId.
     */
    @OneToMany(mappedBy = "projet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tache> taches = new ArrayList<>();

    /** Réservé à JPA. */
    protected Projet() {
    }

    public Projet(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du projet est obligatoire");
        }
        this.nom = nom;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    /** Deux projets non encore sauvegardés (id null) ne sont jamais égaux. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Projet autre)) return false;
        return id != null && id.equals(autre.id);
    }

    /** Constant : ne change pas quand la base attribue l'id. */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    /** Ne lit pas la liste des tâches (LAZY) : utilisable hors transaction. */
    @Override
    public String toString() {
        return "Projet #" + id + " " + nom;
    }
}
