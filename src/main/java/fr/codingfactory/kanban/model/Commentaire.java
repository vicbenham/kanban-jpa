package fr.codingfactory.kanban.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class Commentaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String texte;

    private LocalDateTime dateCreation;

    @ManyToOne
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @ManyToOne
    @JoinColumn(name = "tache_id", nullable = false)
    private Tache tache;

    protected Commentaire() {
    }

    public Commentaire(String texte, Utilisateur utilisateur, Tache tache) {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("Le texte du commentaire est obligatoire");
        }
        if (utilisateur == null) {
            throw new IllegalArgumentException("L'utilisateur est obligatoire");
        }
        if (tache == null) {
            throw new IllegalArgumentException("La tâche est obligatoire");
        }
        this.texte = texte;
        this.utilisateur = utilisateur;
        this.tache = tache;
        this.dateCreation = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getTexte() {
        return texte;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public Tache getTache() {
        return tache;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Commentaire autre)) return false;
        return id != null && id.equals(autre.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return utilisateur.getNom() + " le " + dateCreation + " : " + texte;
    }
}
