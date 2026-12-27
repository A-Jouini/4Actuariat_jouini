package tn.esprit.backend.dto;

import tn.esprit.backend.entity.Projet;

/** Champs qu'un client peut envoyer ; l'entite de la base n'est jamais remplie directement par la requete. */
public record ProjetRequest(Long id, String sujet) implements UpdateRequest {

    public Projet toEntity(Long entityId) {
        return Projet.builder()
                .id(entityId)
                .sujet(sujet)
                .build();
    }
}
