package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Equipe;

/** Champs qu'un client peut envoyer ; l'entite de la base n'est jamais remplie directement par la requete. */
public record EquipeRequest(Long id, String nom, String specialite, EntrepriseRequest entreprise) implements UpdateRequest {

    public Equipe toEntity(Long entityId) {
        return Equipe.builder()
                .id(entityId)
                .nom(nom)
                .specialite(specialite)
                .entreprise(entreprise == null ? null : entreprise.toEntity(entreprise.id()))
                .build();
    }
}
