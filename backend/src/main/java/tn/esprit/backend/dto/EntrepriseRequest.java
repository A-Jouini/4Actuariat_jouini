package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Entreprise;

/** Champs qu'un client peut envoyer ; l'entite de la base n'est jamais remplie directement par la requete. */
public record EntrepriseRequest(Long id, String nom, String adresse) implements UpdateRequest {

    public Entreprise toEntity(Long entityId) {
        return Entreprise.builder()
                .id(entityId)
                .nom(nom)
                .adresse(adresse)
                .build();
    }
}
