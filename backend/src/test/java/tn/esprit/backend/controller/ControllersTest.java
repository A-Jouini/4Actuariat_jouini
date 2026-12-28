package tn.esprit.backend.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.exception.ResourceNotFoundException;
import tn.esprit.backend.service.IEntrepriseService;
import tn.esprit.backend.service.IEquipeService;
import tn.esprit.backend.service.IProjetDetailleService;
import tn.esprit.backend.service.IProjetService;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Couche web seule : les services sont simules, aucune base de donnees. */
@WebMvcTest
class ControllersTest {

    @Autowired MockMvc mvc;
    @MockitoBean IEntrepriseService entrepriseService;
    @MockitoBean IEquipeService equipeService;
    @MockitoBean IProjetService projetService;
    @MockitoBean IProjetDetailleService detailleService;

    @Test
    void createsAnEntrepriseFromJson() throws Exception {
        when(entrepriseService.addEntreprise(argThat(e -> "ESPRIT".equals(e.getNom()))))
                .thenReturn(Entreprise.builder().id(1L).nom("ESPRIT").build());
        mvc.perform(post("/entreprise/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"ESPRIT\",\"adresse\":\"Ariana\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.equipes").doesNotExist());
    }

    @Test
    void listsEntreprises() throws Exception {
        when(entrepriseService.getAllEntreprises())
                .thenReturn(List.of(Entreprise.builder().nom("A").build(), Entreprise.builder().nom("B").build()));
        mvc.perform(get("/entreprise/all")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].nom").value("B"));
    }

    @Test
    void deletesAnEntreprise() throws Exception {
        mvc.perform(delete("/entreprise/delete/7")).andExpect(status().isOk());
        verify(entrepriseService).deleteEntreprise(7L);
    }

    @Test
    void unknownEntrepriseReturns404() throws Exception {
        when(entrepriseService.getEntrepriseById(99L)).thenThrow(new ResourceNotFoundException("Entreprise", 99L));
        mvc.perform(get("/entreprise/get/99")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Entreprise introuvable (id=99)"));
    }

    @Test
    void assignsAnEquipeAndReturnsIt() throws Exception {
        when(equipeService.assignEquipeToEntreprise(1L, 2L)).thenReturn(
                Equipe.builder().id(1L).entreprise(Entreprise.builder().id(2L).build()).build());
        mvc.perform(put("/equipe/assign-entreprise/1/2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.entreprise.id").value(2));
    }

    @Test
    void assignToUnknownProjetReturns404() throws Exception {
        when(equipeService.assignEquipeToProjet(1L, 99L)).thenThrow(new ResourceNotFoundException("Projet", 99L));
        mvc.perform(put("/equipe/assign-projet/1/99")).andExpect(status().isNotFound());
    }

    @Test
    void updateOfUnknownProjetReturns404() throws Exception {
        when(projetService.updateProjet(any())).thenThrow(new ResourceNotFoundException("Projet", 99L));
        mvc.perform(put("/projet/update").contentType(MediaType.APPLICATION_JSON).content("{\"id\":99}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void readsAProjet() throws Exception {
        when(projetService.getProjetById(1L)).thenReturn(Projet.builder().id(1L).sujet("DevOps").build());
        mvc.perform(get("/projet/get/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.sujet").value("DevOps"));
    }

    @Test
    void listsTheDetailsOfAProjet() throws Exception {
        when(detailleService.getProjetDetaillesByProjet(1L))
                .thenReturn(List.of(ProjetDetaille.builder().technologie("Docker").build()));
        mvc.perform(get("/projet-detaille/by-projet/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].technologie").value("Docker"));
    }

    /** Un ajout ne doit jamais ecraser un enregistrement existant : l'id envoye est ignore. */
    @Test
    void addIgnoresTheIdSentByTheClient() throws Exception {
        send(post("/entreprise/add"), "{\"id\":5,\"nom\":\"ESPRIT\",\"adresse\":\"Ariana\"}");
        verify(entrepriseService).addEntreprise(argThat(e -> e.getId() == null
                && "ESPRIT".equals(e.getNom()) && "Ariana".equals(e.getAdresse())));

        send(post("/equipe/add"), "{\"id\":5,\"nom\":\"Data\",\"specialite\":\"IA\",\"entreprise\":{\"id\":2}}");
        verify(equipeService).addEquipe(argThat(e -> e.getId() == null
                && "Data".equals(e.getNom()) && e.getEntreprise().getId() == 2L));

        send(post("/projet/add"), "{\"id\":5,\"sujet\":\"DevOps\"}");
        verify(projetService).addProjet(argThat(p -> p.getId() == null && "DevOps".equals(p.getSujet())));

        send(post("/projet-detaille/add"), "{\"id\":5,\"technologie\":\"Docker\",\"dateDebut\":\"2026-12-27\"}");
        verify(detailleService).addProjetDetaille(argThat(d -> d.getId() == null
                && "Docker".equals(d.getTechnologie()) && LocalDate.of(2026, 12, 27).equals(d.getDateDebut())));
    }

    @Test
    void updateKeepsTheIdSentByTheClient() throws Exception {
        send(put("/entreprise/update"), "{\"id\":5,\"nom\":\"ESPRIT\"}");
        verify(entrepriseService).updateEntreprise(argThat(e -> e.getId() == 5L));

        send(put("/equipe/update"), "{\"id\":5,\"nom\":\"Data\"}");
        verify(equipeService).updateEquipe(argThat(e -> e.getId() == 5L && e.getEntreprise() == null));

        send(put("/projet/update"), "{\"id\":5,\"sujet\":\"DevOps\"}");
        verify(projetService).updateProjet(argThat(p -> p.getId() == 5L));

        send(put("/projet-detaille/update"), "{\"id\":5,\"coutProvisoire\":12.5}");
        verify(detailleService).updateProjetDetaille(argThat(d -> d.getId() == 5L && d.getCoutProvisoire() == 12.5));
    }

    @ParameterizedTest
    @ValueSource(strings = {"entreprise", "equipe", "projet", "projet-detaille"})
    void updateWithoutIdReturns400(String resource) throws Exception {
        mvc.perform(put("/" + resource + "/update").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(entrepriseService, equipeService, projetService, detailleService);
    }

    /** Sans l'en-tete Access-Control-Allow-Origin, le navigateur bloque l'appel d'un autre site. */
    @Test
    void otherWebsitesAreNotAllowedToCallTheApi() throws Exception {
        mvc.perform(get("/entreprise/all").header("Origin", "http://autre-site.example"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        mvc.perform(options("/entreprise/add").header("Origin", "http://autre-site.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    private void send(MockHttpServletRequestBuilder request, String json) throws Exception {
        mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isOk());
    }
}
