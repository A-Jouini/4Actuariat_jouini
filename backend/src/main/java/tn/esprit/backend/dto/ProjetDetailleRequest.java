package tn.esprit.backend.dto;

import tn.esprit.backend.entity.ProjetDetaille;

import java.time.LocalDate;

/** Champs qu'un client peut envoyer ; l'entite de la base n'est jamais remplie directement par la requete. */
public record ProjetDetailleRequest(Long id, String description, String technologie,
                                    Double coutProvisoire, LocalDate dateDebut) implements UpdateRequest {

    public ProjetDetaille toEntity(Long entityId) {
        return ProjetDetaille.builder()
                .id(entityId)
                .description(description)
                .technologie(technologie)
                .coutProvisoire(coutProvisoire)
                .dateDebut(dateDebut)
                .build();
    }
}
