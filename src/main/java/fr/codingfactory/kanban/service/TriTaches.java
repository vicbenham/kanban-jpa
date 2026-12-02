package fr.codingfactory.kanban.service;

import org.springframework.data.domain.Sort;

public enum TriTaches {
    ECHEANCE(Sort.by(Sort.Order.asc("echeance").nullsLast(), Sort.Order.asc("id"))),
    TITRE(Sort.by("titre", "id")),
    STATUT(Sort.by("statut", "id")),
    PLUS_RECENTES(Sort.by(Sort.Direction.DESC, "id"));

    private final Sort sort;

    TriTaches(Sort sort) {
        this.sort = sort;
    }

    public Sort getSort() {
        return sort;
    }
}
