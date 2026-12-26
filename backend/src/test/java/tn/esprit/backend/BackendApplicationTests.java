package tn.esprit.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.service.IEntrepriseService;
import tn.esprit.backend.service.IEquipeService;
import tn.esprit.backend.service.IProjetService;

import static org.assertj.core.api.Assertions.assertThat;

/** Demarre toute l'application sur H2 et verifie un parcours reel jusqu'a la base. */
@SpringBootTest
@ActiveProfiles("test")
class BackendApplicationTests {

    @Autowired IEntrepriseService entrepriseService;
    @Autowired IEquipeService equipeService;
    @Autowired IProjetService projetService;
    @Autowired JdbcTemplate jdbc;

    @Test
    void updatingAnEquipeKeepsItsProjets() {
        Entreprise entreprise = entrepriseService.addEntreprise(Entreprise.builder().nom("ESPRIT").build());
        Projet projet = projetService.addProjet(Projet.builder().sujet("DevOps").build());
        Equipe equipe = equipeService.addEquipe(Equipe.builder().nom("A").build());
        equipeService.assignEquipeToEntreprise(equipe.getId(), entreprise.getId());
        equipeService.assignEquipeToProjet(equipe.getId(), projet.getId());

        // Comme le frontend : la requete ne contient pas la liste des projets
        equipeService.updateEquipe(Equipe.builder().id(equipe.getId()).nom("B").entreprise(entreprise).build());

        assertThat(equipeService.getEquipesByEntreprise(entreprise.getId()))
                .singleElement().extracting(Equipe::getNom).isEqualTo("B");
        assertThat(jdbc.queryForObject("select count(*) from equipes_projets", Integer.class)).isEqualTo(1);
    }
}
