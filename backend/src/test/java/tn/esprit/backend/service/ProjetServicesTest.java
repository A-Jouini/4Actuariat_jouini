package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.exception.ResourceNotFoundException;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.ProjetDetailleServiceImpl;
import tn.esprit.backend.service.impl.ProjetServiceImpl;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjetServicesTest {

    @Mock ProjetRepository projetRepository;
    @Mock ProjetDetailleRepository detailleRepository;
    @InjectMocks ProjetServiceImpl projetService;
    @InjectMocks ProjetDetailleServiceImpl detailleService;

    private final Projet projet = Projet.builder().id(1L).sujet("DevOps").build();

    @Test
    void updateProjetChangesTheSujet() {
        when(projetRepository.findById(1L)).thenReturn(Optional.of(projet));
        when(projetRepository.save(projet)).thenReturn(projet);
        assertThat(projetService.updateProjet(Projet.builder().id(1L).sujet("CI/CD").build()).getSujet())
                .isEqualTo("CI/CD");
    }

    @Test
    void getUnknownProjetFails() {
        when(projetRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> projetService.getProjetById(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateDetailleKeepsItsProjet() {
        ProjetDetaille existing = ProjetDetaille.builder().id(5L).description("v1").projet(projet).build();
        when(detailleRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(detailleRepository.save(existing)).thenReturn(existing);

        LocalDate debut = LocalDate.of(2026, 9, 1);
        ProjetDetaille result = detailleService.updateProjetDetaille(ProjetDetaille.builder()
                .id(5L).description("v2").technologie("Docker").coutProvisoire(100.0).dateDebut(debut).build());

        assertThat(result.getDescription()).isEqualTo("v2");
        assertThat(result.getTechnologie()).isEqualTo("Docker");
        assertThat(result.getCoutProvisoire()).isEqualTo(100.0);
        assertThat(result.getDateDebut()).isEqualTo(debut);
        assertThat(result.getProjet()).isSameAs(projet);
    }

    @Test
    void assignDetailleLinksTheProjet() {
        ProjetDetaille detaille = ProjetDetaille.builder().id(5L).build();
        when(detailleRepository.findById(5L)).thenReturn(Optional.of(detaille));
        when(projetRepository.findById(1L)).thenReturn(Optional.of(projet));
        when(detailleRepository.save(detaille)).thenReturn(detaille);
        assertThat(detailleService.assignProjetDetailleToProjet(5L, 1L).getProjet()).isSameAs(projet);
    }

    @Test
    void assignUnknownDetailleFails() {
        when(detailleRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> detailleService.assignProjetDetailleToProjet(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("ProjetDetaille");
    }
}
