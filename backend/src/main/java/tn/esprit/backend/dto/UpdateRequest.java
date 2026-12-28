package tn.esprit.backend.dto;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Une modification doit dire quel enregistrement changer : sans id, la reponse est 400 et non 500. */
public interface UpdateRequest {

    Long id();

    default Long requiredId() {
        if (id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'id est obligatoire pour une modification");
        }
        return id();
    }
}
